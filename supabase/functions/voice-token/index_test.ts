import {handleVoiceToken} from './handler.ts';
import {TokenVerifier} from 'npm:livekit-server-sdk@2.20.1';

Deno.test('call tokens are participant-only, accepted-call-only and microphone-only',async()=>{
 const assert=(value:unknown,message='Assertion failed')=>{if(!value)throw new Error(message);};
 const env={SUPABASE_URL:'https://example.supabase.co',SUPABASE_ANON_KEY:'public-test-key',LIVEKIT_URL:'wss://test.livekit.cloud',LIVEKIT_API_KEY:'test-api-key',LIVEKIT_API_SECRET:'test-only-livekit-secret-never-use-in-production'};
 const old=Object.fromEntries(Object.keys(env).map(k=>[k,Deno.env.get(k)]));
 for(const [k,v] of Object.entries(env))Deno.env.set(k,v);
 const originalFetch=globalThis.fetch;
 const callId='55555555-5555-4555-8555-555555555555';
 let caller='alice',status='ACCEPTED',expires=new Date(Date.now()+60000).toISOString(),deleted=false;
 globalThis.fetch=async(input)=>{
  const url=String(input);
  if(url.endsWith('/auth/v1/user'))return Response.json({id:caller});
  if(url.includes('/rest/v1/voice_calls'))return Response.json([{id:callId,caller_id:'alice',callee_id:'bob',status,expires_at:expires}]);
  if(url.includes('DeleteRoom')){deleted=true;return Response.json({});}
  throw new Error('Unexpected network request');
 };
 const request=(body:unknown,auth=true)=>handleVoiceToken(new Request('https://example/voice-token',{method:'POST',headers:auth?{Authorization:'Bearer test'}:{},body:JSON.stringify(body)}));
 try {
  assert((await request({callId},false)).status===401);
  caller='stranger';assert((await request({callId})).status===403);
  caller='alice';status='RINGING';assert((await request({callId})).status===409);
  status='ACCEPTED';expires=new Date(Date.now()-1000).toISOString();assert((await request({callId})).status===409);
  expires=new Date(Date.now()+60000).toISOString();
  const response=await request({callId});assert(response.status===200);
  const body=await response.json();
  assert(!('key' in body) && !('secret' in body));
  const claims=await new TokenVerifier(env.LIVEKIT_API_KEY,env.LIVEKIT_API_SECRET).verify(body.token);
  assert(claims.sub==='alice');assert(claims.video?.room==='0brocker-'+callId);
  assert(claims.video?.roomJoin===true && claims.video?.canPublishData===false);
  assert(JSON.stringify(claims.video?.canPublishSources)===JSON.stringify(['microphone']));
  const now=Math.floor(Date.now()/1000);
  assert((claims.exp??0)>now && (claims.exp??0)<=now+61);
  assert((await request({callId,end:true})).status===409);
  status='ENDED';assert((await request({callId,end:true})).status===200);assert(deleted);
  assert((await request({callId:'invalid'})).status===400);
  assert((await request({data:'a'.repeat(1100)})).status===413);
 } finally {
  globalThis.fetch=originalFetch;
  for(const [k,v] of Object.entries(old)){if(v===undefined)Deno.env.delete(k);else Deno.env.set(k,v);}
 }
});
