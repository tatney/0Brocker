import test from 'node:test';
import assert from 'node:assert/strict';
import {loadConfig,runLoad} from '../../scripts/staging-load.mjs';
const env={STAGING_PROJECT_REF:'synthetic-stage',STAGING_SUPABASE_URL:'https://synthetic-stage.supabase.co',CONFIRM_STAGING_LOAD:'synthetic-stage',STAGING_ANON_KEY:'synthetic'};
test('load runner refuses production, unconfirmed destinations and excessive traffic',()=>{
 assert.equal(loadConfig(env).workers,4);
 for(const patch of [{STAGING_PROJECT_REF:'snvplaeaoxmuimtpxxpn',STAGING_SUPABASE_URL:'https://snvplaeaoxmuimtpxxpn.supabase.co'},{CONFIRM_STAGING_LOAD:''},{STAGING_SUPABASE_URL:'https://arbitrary.example'},{LOAD_WORKERS:25},{LOAD_REQUESTS:1001}])assert.throws(()=>loadConfig({...env,...patch}));
});
test('load runner bounds concurrency, checks payloads and fails on throttling',async()=>{
 let active=0,peak=0,calls=0;
 const result=await runLoad({...loadConfig(env),requests:10,workers:3},async()=>{
  active++;peak=Math.max(peak,active);calls++;await new Promise(r=>setTimeout(r,5));active--;
  return new Response(JSON.stringify({items:[],next_cursor:null}),{status:200});
 });
 assert.equal(calls,10);assert.equal(peak,3);assert.equal(result.passed,true);
 const rejected=await runLoad({...loadConfig(env),requests:2},async()=>new Response('{}',{status:429}));
 assert.equal(rejected.passed,false);assert.equal(rejected.throttled,2);
});
