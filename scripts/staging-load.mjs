import {mkdir,writeFile} from 'node:fs/promises';
import {pathToFileURL} from 'node:url';

export function loadConfig(env) {
 const base=new URL(env.STAGING_SUPABASE_URL||'https://missing.invalid');
 const ref=env.STAGING_PROJECT_REF;
 if(!ref||ref==='snvplaeaoxmuimtpxxpn'||base.hostname!==`${ref}.supabase.co`||base.protocol!=='https:'||base.username||base.password||base.port||base.pathname!=='/'||base.search||base.hash)
  throw Error('Use a separate Supabase staging project; the live Hive project is blocked.');
 if(env.CONFIRM_STAGING_LOAD!==ref||!env.STAGING_ANON_KEY)throw Error('Set STAGING_ANON_KEY and CONFIRM_STAGING_LOAD to the staging project ref.');
 const bounded=(name,fallback,max)=>{const n=Number(env[name]||fallback);if(!Number.isInteger(n)||n<1||n>max)throw Error(`Invalid ${name}`);return n;};
 return {base:base.origin,key:env.STAGING_ANON_KEY,workers:bounded('LOAD_WORKERS',4,24),requests:bounded('LOAD_REQUESTS',100,1000),p95Ms:bounded('LOAD_P95_MS',2000,30000)};
}

export async function runLoad(config,request=fetch) {
 let index=0;const results=[];const start=Date.now();
 await Promise.all(Array.from({length:config.workers},async()=>{
  while(index<config.requests){const n=index++;const then=Date.now();
   try {
    const r=await request(config.base+'/rest/v1/rpc/discovery_page',{method:'POST',headers:{apikey:config.key,'Content-Type':'application/json'},body:JSON.stringify({p_kind:n%2?'provider':'property',p_limit:30}),signal:AbortSignal.timeout(20000)});
    const data=await r.json();
    results.push({status:r.status,ms:Date.now()-then,valid:r.ok&&Array.isArray(data.items)&&data.items.length<=30&&Object.hasOwn(data,'next_cursor')});
   }catch{results.push({status:0,ms:Date.now()-then,valid:false});}
  }
 }));
 const sorted=results.map(r=>r.ms).sort((a,b)=>a-b),failed=results.filter(r=>!r.valid).length,p95=sorted[Math.ceil(sorted.length*.95)-1];
 return {checkedAt:new Date().toISOString(),requests:results.length,workers:config.workers,durationMs:Date.now()-start,p95Ms:p95,failed,throttled:results.filter(r=>r.status===429).length,passed:failed===0&&p95<=config.p95Ms};
}
if(process.argv[1]&&import.meta.url===pathToFileURL(process.argv[1]).href){
 const report=await runLoad(loadConfig(process.env));
 await mkdir('.scratch',{recursive:true});
 await writeFile('.scratch/staging-load-result.json',JSON.stringify(report,null,2));
 console.log(JSON.stringify(report,null,2));if(!report.passed)process.exitCode=1;
}
