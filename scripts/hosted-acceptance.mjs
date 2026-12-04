import {readFileSync, writeFileSync} from 'node:fs';
import {randomUUID} from 'node:crypto';
const root = new URL('../', import.meta.url);
const load = p => JSON.parse(readFileSync(new URL(p, root), 'utf8').replace(/^\uFEFF/,''));
const env = Object.fromEntries(readFileSync(new URL('admin/.env.local', root),'utf8').split(/\r?\n/).filter(l=>l.includes('=')).map(l=>{const i=l.indexOf('=');return [l.slice(0,i),l.slice(i+1).trim().replace(/^['"]|['"]$/g,'')];}));
const base=env.VITE_SUPABASE_URL,key=env.VITE_SUPABASE_ANON_KEY;
if (!base?.startsWith('https://') || !key) throw Error('Public backend settings missing');
const checks=[];
function check(name,ok) {checks.push({name,passed:!!ok});console.log(`${ok?'PASS':'FAIL'} ${name}`);if(!ok)throw Error(name);}
function skip(name,reason) {checks.push({name,skipped:true,reason});console.log('SKIP '+name+': '+reason);}
async function request(path,{token,method='GET',body}={}) {
 const response=await fetch(base+path,{method,headers:{apikey:key,...(token?{Authorization:'Bearer '+token}:{}),...(body?{'Content-Type':'application/json'}:{}),Prefer:'return=representation'},body:body?JSON.stringify(body):undefined,signal:AbortSignal.timeout(20000)});
 const text=await response.text();let data;try{data=JSON.parse(text)}catch{data=null}
 return {ok:response.ok,status:response.status,data};
}
const rpc=(name,body={},token)=>request('/rest/v1/rpc/'+name,{method:'POST',body,token});
async function run() {
 const accounts=load('.scratch/live-test-accounts.json').accounts;
 const sessions={};
 for(const role of ['CUSTOMER','OWNER','PROVIDER']) {
  const account=accounts.find(a=>a.role===role);if(!account?.userId||!account.password)throw Error('QA fixture missing');
  const login=await request('/auth/v1/token?grant_type=password',{method:'POST',body:{email:account.email,password:account.password}});
  check(`${role} hosted sign-in`,login.ok&&login.data?.user?.id===account.userId);
  sessions[role]={account,token:login.data.access_token,refresh:login.data.refresh_token};
  const profile=await rpc('ensure_my_profile',{},login.data.access_token);check(`${role} profile bootstrap`,profile.ok&&!!profile.data?.id);
 }
 const admin=load('.scratch/live-admin-account.json');
 const login=await request('/auth/v1/token?grant_type=password',{method:'POST',body:{email:admin.email,password:admin.password}});
 check('ADMIN hosted sign-in and trusted admin claim',login.ok&&login.data?.user?.app_metadata?.role==='admin');
 const adminToken=login.data.access_token;
 for(const [fn,body] of [['browse_properties',{}],['browse_providers',{}]]) {
  const result=await rpc(fn,body);check(`Guest ${fn} available`,result.ok&&Array.isArray(result.data));
  if(result.data.length) check(`Guest ${fn} omits private identity fields`,result.data.every(row=>!('verification_application_id' in row)&&!('technician_identity' in row)&&!('owner_id' in row)));
  else skip(`Guest ${fn} identity-field filtering`,'No published fixture returned; covered by local database tests');
 }
 const privateRead=await request('/rest/v1/workspace_records?select=id&limit=1');
 check('Guest cannot read workspace records',privateRead.status===401||privateRead.status===403||(privateRead.ok&&privateRead.data.length===0));
 const c=sessions.CUSTOMER,o=sessions.OWNER;
 for (const role of ['CUSTOMER','OWNER','PROVIDER']) {
  const session=sessions[role];
  const conversations=await rpc('my_conversations',{},session.token);
  check(`${role} private unread conversation RPC`,conversations.ok&&Array.isArray(conversations.data)&&conversations.data.every(row=>(row.customer_id===session.account.userId||row.owner_id===session.account.userId)&&Number.isInteger(row.unread_count)&&row.unread_count>=0));
  const location=await rpc('booking_location',{p_booking:-1},session.token);
  check(`${role} private booking location RPC available`,location.ok&&Array.isArray(location.data)&&location.data.length===0);
 }
 const guestConversations=await rpc('my_conversations');
 check('Guest cannot call private unread conversation RPC',!guestConversations.ok&&[401,403].includes(guestConversations.status));
 const guestLocation=await rpc('booking_location',{p_booking:-1});
 check('Guest cannot call private booking location RPC',!guestLocation.ok&&[401,403].includes(guestLocation.status));
 const unassignedLocation=await rpc('share_booking_location',{p_booking:-1,p_lat:0,p_lng:0},sessions.PROVIDER.token);
 check('Unassigned provider cannot share booking location',!unassignedLocation.ok&&unassignedLocation.status>=400&&unassignedLocation.status<500);
 const rawLocation=await request('/rest/v1/booking_locations?select=booking_id&limit=1',{token:c.token});
 check('Customer cannot read raw booking location table',!rawLocation.ok&&[401,403].includes(rawLocation.status));
 const created=await request('/rest/v1/workspace_records',{method:'POST',token:o.token,body:{user_id:o.account.userId,workspace:'OWNER',kind:'REMINDER',title:'QA acceptance '+randomUUID(),detail:'Temporary isolated permissions check; removed automatically'}});
 check('Owner can create own workspace record',created.ok&&created.data?.length===1);
 const id=created.data[0].id,filter=`id=eq.${encodeURIComponent(id)}&user_id=eq.${o.account.userId}`;
 try {
  const other=await request(`/rest/v1/workspace_records?select=id&${filter}`,{token:c.token});check('Customer cannot read owner QA record',other.ok&&other.data.length===0);
  const administrative=await request(`/rest/v1/workspace_records?select=id&${filter}`,{token:adminToken});check('Admin can read owner QA record',administrative.ok&&administrative.data.length===1);
  const patch=await request(`/rest/v1/workspace_records?${filter}`,{method:'PATCH',token:adminToken,body:{done:true}});check('Admin read access does not grant owner-record writes',(patch.ok&&patch.data.length===0)||patch.status===403);
  const own=await request(`/rest/v1/workspace_records?select=done&${filter}`,{token:o.token});check('Owner QA record remains unchanged',own.ok&&own.data[0]?.done===false);
 } finally {
  const removed=await request(`/rest/v1/workspace_records?${filter}`,{method:'DELETE',token:o.token});check('Temporary QA workspace record removed',removed.ok&&removed.data.length===1);
 }
 const refreshed=await request('/auth/v1/token?grant_type=refresh_token',{method:'POST',body:{refresh_token:c.refresh}});check('Customer refresh token works',refreshed.ok&&!!refreshed.data?.access_token);
 for(const role of ['OWNER','PROVIDER']) {
  const {token}=sessions[role];const applications=await request('/rest/v1/verification_applications?select=id,status,kind',{token});check(`${role} verification queue readable`,applications.ok&&Array.isArray(applications.data));
  const app=applications.data.find(a=>a.status==='pending');
  if(app) {
   const other=await request(`/rest/v1/verification_applications?select=id&id=eq.${app.id}`,{token:c.token});check(`Customer cannot read ${role} verification`,other.ok&&other.data.length===0);
   const name=role==='OWNER'?'publish_verified_property':'register_verified_provider';
   const blocked=await rpc(name,role==='OWNER'?{p_id:app.id}:{p_id:app.id,p_profile:{name:'QA must not activate',diagnostic_fee:0,lat:0,lng:0}},token);
   check(`Pending ${role} cannot publish or activate`,!blocked.ok&&blocked.status>=400&&blocked.status<500);
  } else skip(`${role} pending verification restrictions`,'No pending QA application');
 }
}
let failure;
try {await run()}catch(e){failure=e.message;console.error('Acceptance stopped:',failure);process.exitCode=1}
writeFileSync(new URL('.scratch/hosted-acceptance-current.json',root),JSON.stringify({checkedAt:new Date().toISOString(),checks,failure,limits:['No verified live QA provider/property was activated','Dispatch, private-photo upload, notification delivery and native realtime require isolated qualified fixtures; not claimed by this run']},null,2));
