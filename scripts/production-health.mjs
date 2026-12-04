import {readFileSync} from 'node:fs';
let local={};
try {local=Object.fromEntries(readFileSync(new URL('../admin/.env.local',import.meta.url),'utf8').split(/\r?\n/).filter(l=>l.includes('=')).map(l=>{const i=l.indexOf('=');return[l.slice(0,i).trim(),l.slice(i+1).trim().replace(/^['"]|['"]$/g,'')]}));} catch {}
const base=process.env.SUPABASE_URL||local.VITE_SUPABASE_URL;
const key=process.env.SUPABASE_ANON_KEY||local.VITE_SUPABASE_ANON_KEY;
if(!base?.startsWith('https://')||!key)throw Error('Set SUPABASE_URL and SUPABASE_ANON_KEY');
const checks=[];
for(const endpoint of ['browse_properties','browse_providers']) {
 const start=Date.now();
 try {
  const response=await fetch(base.replace(/\/$/,'')+'/rest/v1/rpc/'+endpoint,{method:'POST',headers:{apikey:key,'Content-Type':'application/json'},body:'{}',signal:AbortSignal.timeout(20000)});
  const data=await response.json();
  const safe=Array.isArray(data)&&data.every(row=>!['owner_id','technician_identity','verification_application_id'].some(field=>field in row));
  checks.push({endpoint,passed:response.ok&&safe,status:response.status,durationMs:Date.now()-start,records:Array.isArray(data)?data.length:null});
 } catch {checks.push({endpoint,passed:false,durationMs:Date.now()-start,error:'Request failed or timed out'});}
}
console.log(JSON.stringify({checkedAt:new Date().toISOString(),checks},null,2));
if(checks.some(c=>!c.passed))process.exitCode=1;
