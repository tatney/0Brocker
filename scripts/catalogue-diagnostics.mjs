import {readFileSync,writeFileSync} from 'node:fs';
const root=new URL('../',import.meta.url);
const json=p=>JSON.parse(readFileSync(new URL(p,root),'utf8').replace(/^\uFEFF/,''));
const env=Object.fromEntries(readFileSync(new URL('admin/.env.local',root),'utf8').split(/\r?\n/).filter(l=>l.includes('=')).map(l=>{const i=l.indexOf('=');return [l.slice(0,i),l.slice(i+1).trim().replace(/^['"]|['"]$/g,'')]}));
let token;
async function req(path,body){const r=await fetch(env.VITE_SUPABASE_URL+path,{method:body?'POST':'GET',headers:{apikey:env.VITE_SUPABASE_ANON_KEY,...(token?{Authorization:'Bearer '+token}:{}),'Content-Type':'application/json'},body:body?JSON.stringify(body):undefined,signal:AbortSignal.timeout(20000)});if(!r.ok)throw Error('Read check failed: '+r.status+' '+path.split('?')[0]);return r.json();}
async function rows(table,fields){let out=[];for(let offset=0;;offset+=1000){const page=await req(`/rest/v1/${table}?select=${fields}&order=id&limit=1000&offset=${offset}`);out.push(...page);if(page.length<1000)return out;}}
const counts=values=>values.reduce((a,v)=>(a[v]=(a[v]??0)+1,a),{});
const admin=json('.scratch/live-admin-account.json');
const login=await req('/auth/v1/token?grant_type=password',{email:admin.email,password:admin.password});
if(login.user?.app_metadata?.role!=='admin')throw Error('Trusted admin required');token=login.access_token;
const properties=await rows('properties','id,verification_application_id');
const providers=await rows('service_providers','id,category,status,verification_application_id');
const apps=await rows('verification_applications','id,kind,status,record_id,subject,applicant_id');
const evidence=await rows('verification_evidence','id,application_id,kind,verified,expires_at');
const qa=new Set(json('.scratch/live-test-accounts.json').accounts.map(a=>a.userId));
const results={checkedAt:new Date().toISOString(),properties:{total:properties.length},providers:{total:providers.length,statuses:counts(providers.map(p=>p.status))},applications:{total:apps.length,statuses:counts(apps.map(a=>a.status)),kinds:counts(apps.map(a=>a.kind)),knownQaApplications:apps.filter(a=>qa.has(a.applicant_id)).length},evidence:{total:evidence.length,verified:evidence.filter(e=>e.verified).length,expired:evidence.filter(e=>e.expires_at&&Date.parse(e.expires_at)<=Date.now()).length}};
for(const [name,list,kind] of [['properties',properties,'property'],['providers',providers,'provider']]){
 const reasons=[];let active=0;
 for(const row of list){
  const app=apps.find(a=>a.id===row.verification_application_id);
  if(!row.verification_application_id){reasons.push('No linked verification application');continue;}
  if(!app){reasons.push('Linked verification application unavailable');continue;}
  if(app.status!=='approved'){reasons.push('Verification '+app.status);continue;}
  if(app.kind!==kind||String(app.record_id)!==String(row.id)){reasons.push('Verification record mismatch');continue;}
  const ready=await req('/rest/v1/rpc/verification_ready',{p_id:app.id});
  if(!ready){reasons.push('Approved but evidence requirements not currently satisfied');continue;}
  active++;if(name==='providers'&&row.status!=='AVAILABLE')reasons.push('Verified provider is not AVAILABLE');
 }
 results[name].activeVerification=active;results[name].exclusionReasons=counts(reasons);
}
for(const name of ['browse_properties','browse_providers'])results[name+'Count']=(await req('/rest/v1/rpc/'+name,{})).length;
writeFileSync(new URL('.scratch/catalogue-diagnostics.json',root),JSON.stringify(results,null,2));
console.log(JSON.stringify(results,null,2));
