import {reserveEdgeBudget} from '../_shared/request-budget.ts';
type Options={env?:(name:string)=>string|undefined;fetcher?:typeof fetch};
export async function handleAccountProfile(req:Request,options:Options={}) {
 const cors={'Access-Control-Allow-Origin':'*','Access-Control-Allow-Headers':'authorization,apikey,content-type,x-client-info','Access-Control-Allow-Methods':'POST,OPTIONS','Cache-Control':'no-store'};
 const reply=(status:number,body:unknown)=>new Response(JSON.stringify(body),{status,headers:{...cors,'Content-Type':'application/json'}});
 if(req.method==='OPTIONS')return new Response(null,{status:204,headers:cors});
 if(req.method!=='POST')return reply(405,{error:'POST required'});
 const env=options.env??((name:string)=>Deno.env.get(name)),fetcher=options.fetcher??fetch;
 const base=env('SUPABASE_URL'),anon=env('SUPABASE_ANON_KEY'),secret=env('SUPABASE_SERVICE_ROLE_KEY');
 if(!base||!anon||!secret)return reply(503,{error:'Account management is not configured'});
 const auth=req.headers.get('Authorization');if(!auth?.startsWith('Bearer '))return reply(401,{error:'Sign in required'});
 const request=(path:string,init:RequestInit={})=>fetcher(base+path,{...init,signal:AbortSignal.timeout(15000)});
 const server={apikey:secret,Authorization:'Bearer '+secret,'Content-Type':'application/json'};
 try {
  const response=await request('/auth/v1/user',{headers:{apikey:anon,Authorization:auth}});
  if(!response.ok)return reply(401,{error:'Sign in again'});
  const user=await response.json();if(!/^[0-9a-f-]{36}$/i.test(user.id)||user.deleted_at)return reply(401,{error:'Sign in again'});
  const reader=req.body?.getReader();if(!reader)return reply(400,{error:'Request required'});
  const chunks:Uint8Array[]=[];let size=0;while(true){const p=await reader.read();if(p.done)break;size+=p.value.length;if(size>8192){await reader.cancel();return reply(413,{error:'Request too large'});}chunks.push(p.value);}
  const raw=new Uint8Array(size);let cursor=0;for(const c of chunks){raw.set(c,cursor);cursor+=c.length;}
  let body;try{body=JSON.parse(new TextDecoder().decode(raw));}catch{return reply(400,{error:'Invalid request'});}
  if(body.action==='submit-nin') {
   if(body.consent!==true||typeof body.nin!=='string'||!(/^[A-Z0-9]{14}$/).test(body.nin))return reply(400,{error:'Enter your 14-character NIN and agree to identity review'});
   const budget=await reserveEdgeBudget(request,server,user.id,'identity-submit');
   if(!budget.allowed){const response=reply(429,{error:'Too many identity submissions. Please wait.'});response.headers.set('Retry-After',String(budget.retry_after));return response;}
   const encoded=env('ACCOUNT_IDENTITY_KEY');if(!encoded)return reply(503,{error:'Identity submission is not configured. Your NIN was not stored.'});
   const keyBytes=Uint8Array.from(atob(encoded),c=>c.charCodeAt(0));if(keyBytes.length!==32)return reply(503,{error:'Identity submission is not configured'});
   const key=await crypto.subtle.importKey('raw',keyBytes,'AES-GCM',false,['encrypt']);const iv=crypto.getRandomValues(new Uint8Array(12));
   const data=await crypto.subtle.encrypt({name:'AES-GCM',iv,additionalData:new TextEncoder().encode(user.id)},key,new TextEncoder().encode(body.nin));
   const b64=(v:Uint8Array)=>btoa(String.fromCharCode(...v));
   const encrypted=JSON.stringify({v:1,iv:b64(iv),data:b64(new Uint8Array(data))});
   const result=await request('/rest/v1/account_identity_private',{method:'POST',headers:{...server,Prefer:'resolution=merge-duplicates'},body:JSON.stringify({user_id:user.id,nin_ciphertext:encrypted,nin_last4:body.nin.slice(-4),status:'SUBMITTED',updated_at:new Date().toISOString()})});
   if(!result.ok)return reply(502,{error:'Could not save your identity. Please retry.'});
   return reply(200,{status:'SUBMITTED',nin_last4:body.nin.slice(-4)});
  }
  if(body.action==='delete-account') {
   if(body.confirmation!=='DELETE'||typeof body.password!=='string'||body.password.length<1||body.password.length>1024||!user.email)return reply(400,{error:'Current password and deletion confirmation required'});
   const budget=await reserveEdgeBudget(request,server,user.id,'account-delete');
   if(!budget.allowed){const response=reply(429,{error:'Too many account requests. Please wait.'});response.headers.set('Retry-After',String(budget.retry_after));return response;}
   const verified=await request('/auth/v1/token?grant_type=password',{method:'POST',headers:{apikey:anon,'Content-Type':'application/json'},body:JSON.stringify({email:user.email,password:body.password})});
   if(!verified.ok)return reply(403,{error:'Current password is incorrect'});
   const session=await verified.json();if(session.user?.id!==user.id)return reply(403,{error:'Account verification failed'});
   const queued=await request('/rest/v1/rpc/queue_account_deletion',{method:'POST',headers:server,body:JSON.stringify({p_user:user.id})});
   if(!queued.ok)return reply(502,{error:'Could not prepare account deletion. Please retry.'});
   const files=await request('/storage/v1/object/list/profile-photos',{method:'POST',headers:server,body:JSON.stringify({prefix:user.id+'/',limit:1000,offset:0})});
   if(!files.ok)return reply(502,{error:'Could not prepare account deletion. Please retry.'});
   const rows=await files.json();const prefixes=rows.filter((r:{id?:string})=>r.id).map((r:{name:string})=>user.id+'/'+r.name);
   if(prefixes.length){const removed=await request('/storage/v1/object/profile-photos',{method:'DELETE',headers:server,body:JSON.stringify({prefixes})});if(!removed.ok)return reply(502,{error:'Could not remove your profile pictures. Please retry.'});}
   // Soft deletion preserves shared-record foreign keys while irreversibly disabling this auth account.
   const deleted=await request('/auth/v1/admin/users/'+user.id,{method:'DELETE',headers:server,body:JSON.stringify({should_soft_delete:true})});
   if(!deleted.ok)return reply(502,{error:'Could not close your account. Please retry.'});
   const cleaned=await request('/rest/v1/rpc/finalize_account_deletion',{method:'POST',headers:server,body:JSON.stringify({p_user:user.id})});
   if(!cleaned.ok)return reply(200,{deleted:true,cleanupPending:true,message:'Account access removed. Personal-data cleanup needs operator review.'});
   return reply(200,{deleted:true,cleanupPending:false});
  }
  return reply(400,{error:'Unknown account action'});
 }catch{return reply(502,{error:'Account request could not be completed. Please retry.'});}
}
