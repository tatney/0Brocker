import {readFileSync} from 'node:fs';
let local={};
try {local=Object.fromEntries(readFileSync(new URL('../admin/.env.local',import.meta.url),'utf8').split(/\r?\n/).filter(l=>l.includes('=')).map(l=>{const i=l.indexOf('=');return[l.slice(0,i).trim(),l.slice(i+1).trim().replace(/^['"]|['"]$/g,'')]}));} catch {}
const base=process.env.SUPABASE_URL||local.VITE_SUPABASE_URL;
const key=process.env.SUPABASE_ANON_KEY||local.VITE_SUPABASE_ANON_KEY;
if(!base?.startsWith('https://')||!key)throw Error('Set SUPABASE_URL and SUPABASE_ANON_KEY');
const checks=[];
for(const [endpoint,body] of [['browse_properties',{}],['browse_providers',{}],['discovery_page',{p_kind:'property',p_limit:2}],['discovery_page',{p_kind:'provider',p_limit:2}]]) {
 const start=Date.now();
 try {
  const response=await fetch(base.replace(/\/$/,'')+'/rest/v1/rpc/'+endpoint,{method:'POST',headers:{apikey:key,'Content-Type':'application/json'},body:JSON.stringify(body),signal:AbortSignal.timeout(20000)});
  const data=await response.json();
  const rows=endpoint==='discovery_page'?data?.items:data;
  const safe=Array.isArray(rows)&&rows.every(row=>row&&typeof row==='object'&&!['owner_id','technician_identity','verification_application_id'].some(field=>field in row));
  const bounded=endpoint!=='discovery_page'||(rows?.length<=2&&Object.hasOwn(data,'next_cursor'));
  checks.push({endpoint,kind:body.p_kind,passed:response.ok&&safe&&bounded,status:response.status,durationMs:Date.now()-start,records:Array.isArray(rows)?rows.length:null});
 } catch {checks.push({endpoint,passed:false,durationMs:Date.now()-start,error:'Request failed or timed out'});}
}
console.log(JSON.stringify({checkedAt:new Date().toISOString(),checks},null,2));
if(checks.some(c=>!c.passed))process.exitCode=1;
