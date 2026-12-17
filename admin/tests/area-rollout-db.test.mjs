import test from 'node:test';
import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
import {PGlite} from '@electric-sql/pglite';
import {importBoundary,world,coordinate} from '../src/lib/launch-map.js';

test('boundary coordinate import and map projection preserve location',()=>{
 const p=[32.61,.39];const back=coordinate(world(p,15),15);
 assert(Math.abs(back[0]-p[0])<1e-9&&Math.abs(back[1]-p[1])<1e-9);
 assert.deepEqual(importBoundary('{"type":"Polygon","coordinates":[[[32,0],[33,0],[32,1],[32,0]]]}'),[[32,0],[33,0],[32,1]]);
 assert.throws(()=>importBoundary('{"type":"Polygon","coordinates":[[[32,0],[33,0],[32,1],[32,0]],[]]}'),/without holes/);
 assert.throws(()=>importBoundary('[[32,0],[33,0],[32,91]]'),/3–200/);
});

test('launch areas enforce boundaries, roles, destinations, notifications and private 3D assets',async()=>{
 const pg=new PGlite(),q=(sql,args=[])=>pg.query(sql,args);
 const admin='11111111-1111-4111-8111-111111111111',alice='22222222-2222-4222-8222-222222222222',bob='33333333-3333-4333-8333-333333333333';
 const as=async(id,isAdmin=false)=>{await pg.exec('reset role;set role '+(id?'authenticated':'anon'));await q("select set_config('request.jwt.claim.sub',$1,false),set_config('request.jwt.claims',$2,false)",[id??'',JSON.stringify({app_metadata:{role:isAdmin?'admin':'user'}})]);};
 const square=[[32,0],[32.1,0],[32.1,.1],[32,.1]];
 try{
  await pg.exec(`create role anon;create role authenticated;create role service_role bypassrls;create schema auth;
  create table auth.users(id uuid primary key,email text);
  create function auth.uid() returns uuid language sql stable as $$select nullif(current_setting('request.jwt.claim.sub',true),'')::uuid$$;
  create function auth.jwt() returns jsonb language sql stable as $$select coalesce(nullif(current_setting('request.jwt.claims',true),''),'{}')::jsonb$$;
  grant usage on schema auth to anon,authenticated,service_role;
  create schema storage;create table storage.buckets(id text primary key,name text,public boolean);
  create table storage.objects(id uuid default gen_random_uuid(),bucket_id text,name text,primary key(bucket_id,name));
  alter table storage.objects enable row level security;
  grant usage on schema storage to anon,authenticated;grant select,insert on storage.objects to anon,authenticated;`);
  for(const f of ['20260101000000_initial_schema.sql','20261012000000_verification_workflow.sql','20261013000000_marketplace_workflows.sql','20261014000000_native_marketplace.sql','20261102000000_guest_discovery.sql','20261217000000_area_rollout.sql']){
   await pg.exec((await readFile(new URL('../../supabase/migrations/'+f,import.meta.url),'utf8')).replace('create extension if not exists "pgcrypto";',''));
  }
  for(const id of [admin,alice,bob])await q('insert into auth.users values($1,$2)',[id,id+'@example.invalid']);
  await pg.exec(await readFile(new URL('../../supabase/migrations/20261217001000_area_provider_reach.sql',import.meta.url),'utf8'));
  assert.equal((await q('select launch_provider_reaches($1,.05,32.11,2) v',[JSON.stringify(square)])).rows[0].v,true);
  assert.equal((await q('select launch_provider_reaches($1,.05,32.2,2) v',[JSON.stringify(square)])).rows[0].v,false);
  assert.equal((await q('select count(*) n from launch_areas')).rows[0].n,0);
  const valid=async(p)=>(await q('select launch_validate_boundary($1) v',[JSON.stringify(p)])).rows[0].v;
  assert.equal(await valid(square),true);
  assert.equal(await valid([[0,0],[1,1],[1,0],[0,1]]),false);
  assert.equal(await valid([[0,0],[1,0],[2,0]]),false);
  assert.equal(await valid([[0,0],[1,0],[1,1],[1,0]]),false);
  const contains=async(lat,lng)=>(await q('select launch_contains($1,$2,$3) v',[JSON.stringify(square),lat,lng])).rows[0].v;
  assert.equal(await contains(.05,32.05),true);assert.equal(await contains(0,32.05),true);
  assert.equal(await contains(.05,32.2),false);assert.equal(await contains(null,32),false);
  await as(null);assert.equal((await q('select launch_coverage() d')).rows[0].d.enabled,false);
  await assert.rejects(q('select * from launch_interest'),/permission denied/);
  await assert.rejects(q('select admin_launch_overview()'),/permission denied/);
  await as(alice);await assert.rejects(q('select admin_launch_overview()'),/Administrator/);
  await as(admin,true);await assert.rejects(q('select admin_launch_settings(true,false)'),/Prepare at least/);
  const save=async(id,name,status,capabilities,revision=null,boundary=square)=>(await q('select admin_save_launch_area($1,$2,$3,$4,$5,$6) id',[id,name,status,JSON.stringify(boundary),JSON.stringify(capabilities),revision])).rows[0].id;
  const area=await save(null,'Test area','DRAFT',{PROPERTIES:'LIVE',CLEANING:'LIVE',PLUMBING:'PREPARING'});
  await as(null);assert.equal((await q('select launch_coverage() d')).rows[0].d.areas.length,0);
  await as(admin,true);await save(area,'Test area','PREPARING',{PROPERTIES:'LIVE',CLEANING:'LIVE',PLUMBING:'PREPARING'},1);
  await assert.rejects(save(area,'Stale edit','LIVE',{CLEANING:'LIVE'},1),/Area changed/);
  await as(alice);await q("select launch_subscribe($1,'','CLEANING',true)",[area]);await q("select launch_subscribe($1,'','CLEANING',true)",[area]);
  await q("select launch_subscribe(null,'Future town','PLUMBING',true)");
  await as(bob);await q("select launch_subscribe($1,'','CLEANING',true)",[area]);await q("select launch_subscribe($1,'','CLEANING',false)",[area]);
  await as(admin,true);await save(area,'Test area','LIVE',{PROPERTIES:'LIVE',CLEANING:'LIVE',PLUMBING:'PREPARING'},2);
  await pg.exec('reset role');assert.equal((await q('select count(*) n from marketplace_notifications')).rows[0].n,0);
  await as(admin,true);await q('select admin_launch_settings(true,false)');await q('select admin_launch_settings(true,false)');
  await as(alice);const notifications=(await q('select message from marketplace_notifications')).rows;
  assert.equal(notifications.length,1);assert.match(notifications[0].message,/Cleaning.*Test area/);
  const cov=async(lat,lng,cap='CLEANING')=>(await q('select launch_coverage($1,$2,$3) d',[lat,lng,cap])).rows[0].d;
  assert.equal((await cov(.05,32.05)).allowed,true);assert.equal((await cov(.05,32.2)).allowed,false);
  assert.equal((await cov(.05,32.05,'PLUMBING')).allowed,false);
  await as(bob);assert.equal((await q('select * from marketplace_notifications')).rows.length,0);
  await pg.exec('reset role');
  // Exercise the guard on inserts independently of provider qualification guards.
  await pg.exec('create temp table launch_booking_probe(lat real,lng real,service_type text);create trigger probe before insert on launch_booking_probe for each row execute function enforce_launch_destination()');
  await q("insert into launch_booking_probe values(.05,32.05,'CLEANING')");
  await assert.rejects(q("insert into launch_booking_probe values(.05,32.2,'CLEANING')"),/not launched/);
  await assert.rejects(q("insert into launch_booking_probe values(.05,32.05,'PLUMBING')"),/not launched/);
  await assert.rejects(q("insert into launch_booking_probe values(null,null,'CLEANING')"),/not launched/);
  assert.equal((await q("select count(*) n from pg_trigger where tgrelid='marketplace_bookings'::regclass and tgname='launch_booking_destination'")).rows[0].n,1);
  await as(admin,true);
  const scene=(await q("select admin_save_launch_scene(null,$1,'Test capture',$2,'INTERNAL',false) id",[area,JSON.stringify(square)])).rows[0].id;
  await q("insert into storage.objects(bucket_id,name) values('neighbourhood-scenes',$1),('neighbourhood-scenes',$2)",[scene+'/tileset.json',scene+'/tile.glb']);
  await q('select admin_launch_tester($1,$2,now()+interval \'1 day\')',[area,alice]);
  await as(alice);assert.equal((await q('select launch_scenes($1) d',[area])).rows[0].d.length,0);
  await as(admin,true);await q('select admin_launch_settings(true,true)');
  await as(alice);assert.equal((await q('select launch_scenes($1) d',[area])).rows[0].d.length,1);assert.equal((await q('select * from storage.objects')).rows.length,2);
  await as(bob);assert.equal((await q('select launch_scenes($1) d',[area])).rows[0].d.length,0);assert.equal((await q('select * from storage.objects')).rows.length,0);
  await as(null);assert.equal((await q('select * from storage.objects')).rows.length,0);
  await as(admin,true);
  await assert.rejects(q("select admin_save_launch_scene($1,$2,'Test capture',$3,'PUBLIC',false)",[scene,area,JSON.stringify(square)]),/complete review/);
  await q("select admin_save_launch_scene($1,$2,'Test capture',$3,'PUBLIC',true)",[scene,area,JSON.stringify(square)]);
  await as(null);assert.equal((await q('select * from storage.objects')).rows.length,2);
  await as(admin,true);await q('select admin_launch_settings(true,false)');
  await as(null);assert.equal((await q('select * from storage.objects')).rows.length,0);
  assert.equal((await q('select launch_area_properties($1)',[area])).rows.length,0);
  assert.equal((await q('select launch_area_providers($1)',[area])).rows.length,0);
  // Published listings must use private submitted coordinates, not rounded public pins.
  await pg.exec("reset role;insert into verification_requirements values('UG','property','*',true);grant select on properties to anon,authenticated");
  for(const [index,lng] of [32.05,32.3].entries()){
   await as(bob);
   const subject='TEST-PROPERTY-'+index;
   const app=(await q("select submit_verification('property',$1,'UG',$2) id",[subject,JSON.stringify({unit:'A',relationship:'individual_owner',title:subject,location:'Synthetic address',city:'Test city',price_ugx:1000,map_latitude:.05,map_longitude:lng})])).rows[0].id;
   await pg.exec('reset role');
   for(const kind of ['identity','liveness','ownership'])await q("insert into verification_evidence(application_id,subject_id,kind,verified,source_reference,expires_at,details) values($1,$2,$3,true,'ISOLATED-TEST',now()+interval '1 year',$4)",[app,bob,kind,JSON.stringify({property_id:subject,unit:'A',jurisdiction:'UG',owner_id:bob})]);
   await as(admin,true);await q("select review_verification($1,'approve','Synthetic evidence in isolated database')",[app]);
   await as(bob);await q('select publish_verified_property($1)',[app]);
  }
  await as(null);
  assert.equal((await q('select browse_properties()')).rows.length,1);
  assert.equal((await q('select launch_area_properties($1)',[area])).rows.length,1);
  assert.equal((await q('select * from properties')).rows.length,1);
  await as(admin,true);
  // Switching the release system off restores existing discovery without deleting listings.
  await q('select admin_launch_settings(false,false)');
  await as(null);assert.equal((await q('select browse_properties()')).rows.length,2);
  await as(admin,true);await q('select admin_launch_settings(true,false)');
  await as(admin,true);await save(area,'Test area','PAUSED',{PROPERTIES:'LIVE',CLEANING:'LIVE'},3);
  await as(alice);assert.equal((await cov(.05,32.05)).allowed,false);
  assert.equal((await q('select browse_properties()')).rows.length,0);
 }finally{await pg.close();}
});
