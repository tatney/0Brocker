import test from 'node:test';
import assert from 'node:assert/strict';
import {handleAccountProfile} from '../../supabase/functions/account-profile/handler.ts';
const owner='11111111-1111-4111-8111-111111111111';
function fixture({passwordOk=true,configured=true,cleanupOk=true,budget=true}={}) {
 const calls=[];const env={SUPABASE_URL:'https://example.invalid',SUPABASE_ANON_KEY:'anon',SUPABASE_SERVICE_ROLE_KEY:'server-only',...(configured?{ACCOUNT_IDENTITY_KEY:Buffer.alloc(32,7).toString('base64')}:{})};
 const fetcher=async(url,options={})=>{
  calls.push({url,options});
  if(url.endsWith('/auth/v1/user'))return Response.json({id:owner,email:'alice@example.invalid'});
  if(url.endsWith('/rpc/reserve_edge_budget'))return Response.json({allowed:budget,retry_after:60});
  if(url.includes('/token?'))return Response.json(passwordOk?{user:{id:owner},access_token:'fresh-test-token'}:{},{status:passwordOk?200:400});
  if(url.endsWith('/object/list/profile-photos'))return Response.json([{id:'file',name:'avatar.png'}]);
  if(url.endsWith('/rpc/finalize_account_deletion'))return Response.json({}, {status:cleanupOk?200:500});
  return Response.json({});
 };
 const run=(body,auth=true)=>handleAccountProfile(new Request('https://example.invalid/account-profile',{method:'POST',headers:{'Content-Type':'application/json',...(auth?{Authorization:'Bearer user-token'}:{})},body:JSON.stringify(body)}),{env:n=>env[n],fetcher});
 return {calls,env,run};
}
test('account endpoint rejects missing auth, malformed NIN and missing consent',async()=>{
 const f=fixture();assert.equal((await f.run({action:'submit-nin'},false)).status,401);
 assert.equal((await f.run({action:'submit-nin',nin:'bad',consent:true})).status,400);
 assert.equal((await f.run({action:'submit-nin',nin:'CM123456789012'})).status,400);
 assert.equal(f.calls.filter(c=>c.url.includes('/rest/')).length,0);
});
test('NIN uses authenticated owner, authenticated encryption, masked output and no plaintext persistence',async()=>{
 const f=fixture();const response=await f.run({action:'submit-nin',nin:'CM123456789012',consent:true,user_id:'attacker-choice'});assert.equal(response.status,200);
 assert.deepEqual(await response.json(),{status:'SUBMITTED',nin_last4:'9012'});
 const row=JSON.parse(f.calls.find(c=>c.url.endsWith('/account_identity_private')).options.body);assert.equal(row.user_id,owner);assert.equal(row.status,'SUBMITTED');assert(!row.nin_ciphertext.includes('CM123456789012'));
 const value=JSON.parse(row.nin_ciphertext),key=await crypto.subtle.importKey('raw',Buffer.from(f.env.ACCOUNT_IDENTITY_KEY,'base64'),'AES-GCM',false,['decrypt']);
 const plain=await crypto.subtle.decrypt({name:'AES-GCM',iv:Buffer.from(value.iv,'base64'),additionalData:new TextEncoder().encode(owner)},key,Buffer.from(value.data,'base64'));assert.equal(new TextDecoder().decode(plain),'CM123456789012');
 await assert.rejects(crypto.subtle.decrypt({name:'AES-GCM',iv:Buffer.from(value.iv,'base64'),additionalData:new TextEncoder().encode('different-owner')},key,Buffer.from(value.data,'base64')));
});
test('NIN fails closed without server encryption configuration',async()=>{
 const f=fixture({configured:false});assert.equal((await f.run({action:'submit-nin',nin:'CM123456789012',consent:true})).status,503);assert(!f.calls.some(c=>c.url.includes('/account_identity_private')));
});
test('account budgets stop expensive or destructive work with retry guidance',async()=>{
 const f=fixture({budget:false});const response=await f.run({action:'delete-account',password:'password',confirmation:'DELETE'});
 assert.equal(response.status,429);assert.equal(response.headers.get('Retry-After'),'60');
 assert(!f.calls.some(c=>c.url.includes('/token?')||c.options.method==='DELETE'));
});
test('deletion requires exact confirmation and password reauthentication before any destructive call',async()=>{
 const f=fixture({passwordOk:false});assert.equal((await f.run({action:'delete-account',password:'wrong',confirmation:'DELETE'})).status,403);assert(!f.calls.some(c=>c.options.method==='DELETE'));
 const g=fixture();assert.equal((await g.run({action:'delete-account',password:'password',confirmation:'yes'})).status,400);assert(!g.calls.some(c=>c.options.method==='DELETE'));
});
test('deletion removes only authenticated owner photos and auth account then scrubs profile',async()=>{
 const f=fixture();const response=await f.run({action:'delete-account',password:'password',confirmation:'DELETE',user_id:'attacker-choice'});assert.equal(response.status,200);assert.equal((await response.json()).deleted,true);
 const deletion=f.calls.find(c=>c.url.includes('/admin/users/'));assert(deletion.url.endsWith(owner));assert.equal(JSON.parse(deletion.options.body).should_soft_delete,true);
 const cleanup=f.calls.find(c=>c.url.endsWith('/finalize_account_deletion'));assert.deepEqual(JSON.parse(cleanup.options.body),{p_user:owner});
 const files=f.calls.find(c=>c.url.endsWith('/object/profile-photos'));assert.deepEqual(JSON.parse(files.options.body).prefixes,[owner+'/avatar.png']);
});
