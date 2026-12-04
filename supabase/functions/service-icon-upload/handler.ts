import {canonicalIconPng,MAX_ICON_BYTES} from './png.ts';

type Options={env?:(name:string)=>string|undefined;fetcher?:typeof fetch};
export async function handleServiceIconUpload(req:Request,options:Options={}) {
 const cors={'Access-Control-Allow-Origin':'*','Access-Control-Allow-Headers':'authorization, apikey, content-type, x-client-info','Access-Control-Allow-Methods':'POST, OPTIONS','Cache-Control':'no-store'};
 const reply=(status:number,body:unknown)=>new Response(JSON.stringify(body),{status,headers:{...cors,'Content-Type':'application/json'}});
 if(req.method==='OPTIONS')return new Response(null,{status:204,headers:cors});
 if(req.method!=='POST')return reply(405,{error:'POST required'});
 const env=options.env??((name:string)=>Deno.env.get(name)),fetcher=options.fetcher??fetch;
 const base=env('SUPABASE_URL'),anon=env('SUPABASE_ANON_KEY'),secret=env('SUPABASE_SERVICE_ROLE_KEY');
 if(!base||!anon||!secret)return reply(503,{error:'Icon uploads are not configured'});
 const auth=req.headers.get('Authorization');
 if(!auth?.startsWith('Bearer '))return reply(401,{error:'Administrator sign-in required'});
 const serverHeaders={apikey:secret,Authorization:'Bearer '+secret};
 const request=(path:string,init:RequestInit={})=>fetcher(base+path,{...init,signal:AbortSignal.timeout(15000)});
 let pendingId:string|undefined,uploadStarted=false;
 try {
  const identity=await request('/auth/v1/user',{headers:{apikey:anon,Authorization:auth}});
  if(!identity.ok)return reply(401,{error:'Invalid session'});
  const user=await identity.json();
  if(user.app_metadata?.role!=='admin')return reply(403,{error:'Administrator access required'});
  if(!/^[0-9a-f-]{36}$/i.test(user.id))return reply(403,{error:'Invalid account'});
  const reader=req.body?.getReader();if(!reader)return reply(400,{error:'Image required'});
  const parts:Uint8Array[]=[];let size=0;
  while(true){const p=await reader.read();if(p.done)break;size+=p.value.length;if(size>185000){await reader.cancel();return reply(413,{error:'Icon request is too large'});}parts.push(p.value);}
  const raw=new Uint8Array(size);let offset=0;for(const p of parts){raw.set(p,offset);offset+=p.length;}
  let body;try{body=JSON.parse(new TextDecoder().decode(raw));}catch{return reply(400,{error:'Valid image request required'});}
  if(typeof body?.label!=='string'||body.label.trim().length<2||body.label.trim().length>60||typeof body.png!=='string'||body.png.length>174764||!(/^[A-Za-z0-9+/]+={0,2}$/).test(body.png))return reply(400,{error:'Icon name and PNG image required'});
  let image:Uint8Array<ArrayBuffer>;
  try {const decoded=Uint8Array.from(atob(body.png),c=>c.charCodeAt(0));if(decoded.length>MAX_ICON_BYTES)throw Error();image=await canonicalIconPng(decoded);}catch{return reply(400,{error:'Choose a valid PNG or WebP image and upload it through the icon picker'});}
  const hash=Array.from(new Uint8Array(await crypto.subtle.digest('SHA-256',image)),b=>b.toString(16).padStart(2,'0')).join('');
  const existing=await request('/rest/v1/service_icon_assets?select=id,label,published,created_at&image_hash=eq.'+hash,{headers:serverHeaders});
  if(!existing.ok)throw Error('Library unavailable');
  const found=(await existing.json())[0];
  if(found){
   if(found.published)return reply(200,{id:found.id,label:found.label,reused:true});
   const cutoff=new Date(Date.now()-5*60000).toISOString();
   if(!Number.isFinite(Date.parse(found.created_at))||Date.parse(found.created_at)>=Date.parse(cutoff))return reply(409,{error:'This icon is being uploaded. Try again shortly'});
   // Recover an abandoned reservation after a worker crash, without racing a successful publish.
   const stale=await request('/rest/v1/service_icon_assets?id=eq.'+found.id+'&published=eq.false&created_at=lt.'+encodeURIComponent(cutoff),{method:'DELETE',headers:{...serverHeaders,Prefer:'return=representation'}});
   if(!stale.ok)throw Error('Cannot recover icon');
   if((await stale.json()).length!==1)return reply(409,{error:'This icon is being uploaded. Try again shortly'});
   await request('/storage/v1/object/service-icons',{method:'DELETE',headers:{...serverHeaders,'Content-Type':'application/json'},body:JSON.stringify({prefixes:[found.id+'.png']})});
  }
  const recent=await request('/rest/v1/service_icon_assets?select=id&created_by=eq.'+user.id+'&created_at=gte.'+encodeURIComponent(new Date(Date.now()-60000).toISOString())+'&limit=10',{headers:serverHeaders});
  if(!recent.ok)throw Error('Library unavailable');
  if((await recent.json()).length>=10)return reply(429,{error:'Please wait a minute before uploading more icons'});
  const id=crypto.randomUUID();
  const reserved=await request('/rest/v1/service_icon_assets',{method:'POST',headers:{...serverHeaders,'Content-Type':'application/json'},body:JSON.stringify({id,label:body.label.trim(),image_hash:hash,created_by:user.id,published:false})});
  if(reserved.status===409)return reply(409,{error:'This icon is being uploaded. Try again shortly'});
  if(!reserved.ok)throw Error('Cannot reserve icon');
  pendingId=id;uploadStarted=true;
  const uploaded=await request('/storage/v1/object/service-icons/'+id+'.png',{method:'POST',headers:{...serverHeaders,'Content-Type':'image/png','Cache-Control':'max-age=31536000','x-upsert':'false'},body:image});
  if(!uploaded.ok)throw Error('Cannot upload icon');
  const published=await request('/rest/v1/service_icon_assets?id=eq.'+id,{method:'PATCH',headers:{...serverHeaders,'Content-Type':'application/json',Prefer:'return=representation'},body:JSON.stringify({published:true})});
  if(!published.ok||(await published.json()).length!==1)throw Error('Cannot publish icon');
  pendingId=undefined;
  return reply(201,{id,label:body.label.trim(),reused:false});
 } catch {
  if(pendingId){
   // Do not delete a referenced/published icon if the publish response was lost.
   const check=await request('/rest/v1/service_icon_assets?id=eq.'+pendingId+'&select=published',{headers:serverHeaders}).catch(()=>null);
   const rows=check?.ok?await check.json().catch(()=>null):null;
   if(rows?.[0]?.published===false){
    if(uploadStarted)await request('/storage/v1/object/service-icons',{method:'DELETE',headers:{...serverHeaders,'Content-Type':'application/json'},body:JSON.stringify({prefixes:[pendingId+'.png']})}).catch(()=>{});
    await request('/rest/v1/service_icon_assets?id=eq.'+pendingId+'&published=eq.false',{method:'DELETE',headers:serverHeaders}).catch(()=>{});
   }
  }
  return reply(502,{error:'Unable to upload the icon. Please try again'});
 }
}
