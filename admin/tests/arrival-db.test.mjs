import test from 'node:test';
import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
import {PGlite} from '@electric-sql/pglite';
test('Arrival destinations and invitations are private, owner-bound, revocable and expiring',async()=>{
 const pg=new PGlite();const q=(s,a=[])=>pg.query(s,a);
 const owner='11111111-1111-4111-8111-111111111111',stranger='22222222-2222-4222-8222-222222222222',id='aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa';
 const route={id,title:'My apartment',instructions:'Private gate details',waypoints:[{label:'Gate',latitude:.3476,longitude:32.5825}],indoor:[{label:'Lift',x:1,y:0,z:-3}],markerVersion:1};
 const user=async(value)=>{await pg.exec('reset role;set role authenticated');await q("select set_config('request.jwt.claim.sub',$1,false)",[value]);};
 try{
  await pg.exec(`create role anon;create role authenticated;create schema auth;create table auth.users(id uuid primary key);create function auth.uid() returns uuid language sql stable as $$select nullif(current_setting('request.jwt.claim.sub',true),'')::uuid$$;grant usage on schema auth to anon,authenticated;`);
  await q('insert into auth.users values($1),($2)',[owner,stranger]);
  await pg.exec((await readFile(new URL('../../supabase/migrations/20261210000000_hive_arrival.sql',import.meta.url),'utf8')).replace(/^\uFEFF/,''));
  await user(owner);await q('select save_arrival_route($1,$2)',[id,JSON.stringify(route)]);
  assert.equal((await q('select * from my_arrival_routes()')).rows.length,1);
  for(const changed of [{...route,waypoints:[{label:'bad',latitude:91,longitude:0}]},{...route,indoor:[{label:'bad',x:101,y:0,z:0}]},{...route,indoor:[{label:'diagonal',x:80,y:0,z:80}]},{...route,waypoints:[],indoor:[]},{...route,waypoints:Array(41).fill(route.waypoints[0])}])await assert.rejects(q('select save_arrival_route($1,$2)',[id,JSON.stringify(changed)]),/Invalid|route|forty|waypoint/i);
  await assert.rejects(q('select create_arrival_invitation($1,$2)',[id,0]),/expiry/);
  const invitation=(await q('select create_arrival_invitation($1,24) v',[id])).rows[0].v;
  assert.match(invitation.code,/^[a-f0-9]{64}$/);assert.notEqual((await q('select token_hash from arrival_invitations')).rows[0].token_hash,invitation.code);
  await user(stranger);assert.equal((await q('select * from my_arrival_routes()')).rows.length,0);assert.equal((await q('select * from arrival_invitations')).rows.length,0);
  for(const sql of ['select save_arrival_route($1,$2)','select revoke_arrival_invitations($1)','select delete_arrival_route($1)'])await assert.rejects(q(sql,sql.includes('$2')?[id,JSON.stringify(route)]:[id]),/access denied/);
  await assert.rejects(q('select create_arrival_invitation($1,24)',[id]),/access denied/);
  await pg.exec("reset role;set role anon;select set_config('request.jwt.claim.sub','',false)");
  assert.equal((await q('select open_arrival_invitation($1) v',[invitation.code])).rows[0].v.title,'My apartment');
  assert.equal((await q('select open_arrival_invitation($1) v',['f'.repeat(64)])).rows[0].v,null);
  await assert.rejects(q('select * from arrival_routes'),/permission denied/);
  await assert.rejects(q('select create_arrival_invitation($1,24)',[id]),/permission denied/);
  await user(owner);await q('select save_arrival_route($1,$2)',[id,JSON.stringify({...route,title:'Updated apartment'})]);
  assert.equal((await q('select open_arrival_invitation($1) v',[invitation.code])).rows[0].v.title,'Updated apartment');
  await q('select revoke_arrival_invitations($1)',[id]);assert.equal((await q('select open_arrival_invitation($1) v',[invitation.code])).rows[0].v,null);
  const expired=(await q('select create_arrival_invitation($1,1) v',[id])).rows[0].v;
  await pg.exec("reset role;update arrival_invitations set expires_at=now()-interval '1 second' where not revoked");
  await user(stranger);assert.equal((await q('select open_arrival_invitation($1) v',[expired.code])).rows[0].v,null);
  await user(owner);const deleted=(await q('select create_arrival_invitation($1,24) v',[id])).rows[0].v;await q('select delete_arrival_route($1)',[id]);assert.equal((await q('select open_arrival_invitation($1) v',[deleted.code])).rows[0].v,null);
 }finally{await pg.close();}
});
