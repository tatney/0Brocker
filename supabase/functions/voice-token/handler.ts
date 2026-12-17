import { AccessToken, RoomServiceClient, TrackSource } from 'npm:livekit-server-sdk@2.20.1';

// Only room-scoped, short-lived credentials. Never receives a media encryption key.
export async function handleVoiceToken(req: Request) {
 const reply=(status:number,body:unknown)=>new Response(JSON.stringify(body),{status,headers:{'Content-Type':'application/json','Cache-Control':'no-store'}});
 if(req.method!=='POST') return reply(405,{error:'POST required'});
 try {
  const authorization=req.headers.get('Authorization');
  if(!authorization?.startsWith('Bearer ')) return reply(401,{error:'Sign in required'});
  const base=Deno.env.get('SUPABASE_URL'),anon=Deno.env.get('SUPABASE_ANON_KEY');
  const url=Deno.env.get('LIVEKIT_URL'),key=Deno.env.get('LIVEKIT_API_KEY'),secret=Deno.env.get('LIVEKIT_API_SECRET');
  if(!base||!anon||!url?.startsWith('wss://')||!key||!secret) return reply(503,{error:'Voice calling is awaiting LiveKit server configuration'});
  const headers={Authorization:authorization,apikey:anon};
  const identity=await fetch(base+'/auth/v1/user',{headers,signal:AbortSignal.timeout(10000)});
  if(!identity.ok) return reply(401,{error:'Invalid session'});
  const user=await identity.json();
  const reader=req.body?.getReader();if(!reader)return reply(400,{error:'JSON body required'});
  const chunks:Uint8Array[]=[];let size=0;
  while(true){const part=await reader.read();if(part.done)break;size+=part.value.length;if(size>1024){await reader.cancel();return reply(413,{error:'Request too large'});}chunks.push(part.value);}
  const bytes=new Uint8Array(size);let offset=0;for(const part of chunks){bytes.set(part,offset);offset+=part.length;}
  const raw=new TextDecoder().decode(bytes);
  const body=JSON.parse(raw);
  if(body.check===true)return reply(200,{available:true});
  if(typeof body.callId!=='string'||!(/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i).test(body.callId))return reply(400,{error:'Call ID required'});
  const response=await fetch(`${base}/rest/v1/voice_calls?id=eq.${body.callId}&select=id,caller_id,callee_id,status,expires_at`,{headers,signal:AbortSignal.timeout(10000)});
  if(!response.ok)return reply(403,{error:'Call access denied'});
  const rows=await response.json(), call=rows[0];
  if(rows.length!==1||![call.caller_id,call.callee_id].includes(user.id))return reply(403,{error:'Call access denied'});
  const room='0brocker-'+call.id;
  if(body.end===true){
   if(!['ENDED','DECLINED'].includes(call.status))return reply(409,{error:'End the call first'});
   try {await new RoomServiceClient(url.replace(/^wss:/,'https:'),key,secret).deleteRoom(room);}catch{return reply(502,{error:'Room cleanup failed; retry ending the call'});}
   return reply(200,{ended:true});
  }
  if(call.status!=='ACCEPTED'||Date.parse(call.expires_at)<=Date.now())return reply(409,{error:'Call is not active'});
  const token=new AccessToken(key,secret,{identity:user.id,ttl:60});
  token.addGrant({roomJoin:true,room,canPublish:true,canSubscribe:true,canPublishData:false,canPublishSources:[TrackSource.MICROPHONE]});
  return reply(200,{url,token:await token.toJwt()});
 }catch{return reply(500,{error:'Unable to authorize call'});}
}
