import {RoomServiceClient} from 'npm:livekit-server-sdk@2.20.1';

// Read-only service checks apart from signing in with an existing QA account.
// Never prints credentials, JWTs, room names, messages, or account identifiers.
const parseEnv=(raw:string)=>Object.fromEntries(raw.split(/\r?\n/).filter(l=>l.trim()&&!l.startsWith('#')&&l.includes('=')).map(l=>{
 const at=l.indexOf('=');return [l.slice(0,at).trim(),l.slice(at+1).trim().replace(/^['"]|['"]$/g,'')];
}));
const app=parseEnv(await Deno.readTextFile(new URL('../admin/.env.local',import.meta.url)));
const live=parseEnv(await Deno.readTextFile(new URL('../.scratch/livekit-secrets.env',import.meta.url)));
const check=(name:string,ok:boolean)=>{console.log(`${ok?'PASS':'FAIL'} ${name}`);if(!ok)throw new Error(name);};
const client=new RoomServiceClient(live.LIVEKIT_URL.replace(/^wss:/,'https:'),live.LIVEKIT_API_KEY,live.LIVEKIT_API_SECRET);
const rooms=await client.listRooms();
check('LiveKit server credentials accepted',Array.isArray(rooms));
const base=app.VITE_SUPABASE_URL,key=app.VITE_SUPABASE_ANON_KEY;
const endpoint=base+'/functions/v1/voice-token';
const guest=await fetch(endpoint,{method:'POST',headers:{apikey:key,'Content-Type':'application/json'},body:JSON.stringify({check:true})});
check('Anonymous call authorization rejected',[401,403].includes(guest.status));
const fixtures=JSON.parse((await Deno.readTextFile(new URL('../.scratch/live-test-accounts.json',import.meta.url))).replace(/^\uFEFF/,'')).accounts;
const account=fixtures.find((a:{role:string})=>a.role==='CUSTOMER');
const login=await fetch(base+'/auth/v1/token?grant_type=password',{method:'POST',headers:{apikey:key,'Content-Type':'application/json'},body:JSON.stringify({email:account.email,password:account.password})});
check('Existing customer QA session available',login.ok);
const session=await login.json();
const headers={apikey:key,Authorization:'Bearer '+session.access_token,'Content-Type':'application/json'};
const configuration=await fetch(endpoint,{method:'POST',headers,body:JSON.stringify({check:true})});
const config=await configuration.json();
check('Deployed voice function recognizes configured server secrets',configuration.ok&&config.available===true);
const unknown=await fetch(endpoint,{method:'POST',headers,body:JSON.stringify({callId:crypto.randomUUID()})});
check('Nonexistent call cannot receive a join token',unknown.status===403);
console.log('No room, message, call or booking was created. Full two-party media testing remains separate.');
