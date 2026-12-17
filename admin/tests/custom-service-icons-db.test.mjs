import test from 'node:test';
import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
import {PGlite} from '@electric-sql/pglite';

test('custom icon library is server-written, admin-readable and only published assets can be assigned',async()=>{
 const pg=new PGlite();const id='11111111-1111-4111-8111-111111111111',admin='22222222-2222-4222-8222-222222222222';
 try {
  await pg.exec(`create role anon;create role authenticated;create role service_role bypassrls;
   create schema auth;create table auth.users(id uuid primary key);
   create function auth.jwt() returns jsonb language sql stable as $$select coalesce(nullif(current_setting('request.jwt.claims',true),''),'{}')::jsonb$$;
   grant usage on schema auth to authenticated;
   create schema storage;create table storage.buckets(id text primary key,name text,public boolean,file_size_limit bigint,allowed_mime_types text[]);
   create table storage.objects(bucket_id text,name text);alter table storage.objects enable row level security;
   grant usage on schema storage to anon,authenticated;grant select,insert,update,delete on storage.objects to anon,authenticated;
   create policy broad_other_policy on storage.objects for all to anon,authenticated using(true) with check(true);`);
  for(const file of ['20261203000000_service_search_catalogue.sql','20261206000000_service_icons.sql','20261207000000_custom_service_icons.sql'])await pg.exec(await readFile(new URL('../../supabase/migrations/'+file,import.meta.url),'utf8'));
  await pg.query('insert into auth.users values($1)',[admin]);
  await pg.exec('set role authenticated');await pg.query("select set_config('request.jwt.claims',$1,false)",[JSON.stringify({app_metadata:{role:'admin'}})]);
  await assert.rejects(pg.query('insert into service_icon_assets(id,label,image_hash) values($1,$2,$3)',[id,'Custom drop','a'.repeat(64)]),/permission denied/);
  await pg.exec('reset role;set role service_role');
  await pg.query('insert into service_icon_assets(id,label,image_hash,created_by) values($1,$2,$3,$4)',[id,'Custom drop','a'.repeat(64),admin]);
  await pg.exec('reset role;set role authenticated');
  assert.equal((await pg.query('select * from service_icon_assets')).rows.length,0);
  await assert.rejects(pg.query("update service_definitions set icon_asset_id=$1 where name='Plumbing'",[id]),/available uploaded icon/);
  await pg.exec('reset role;set role service_role');await pg.query('update service_icon_assets set published=true where id=$1',[id]);
  await pg.exec('reset role;set role authenticated');
  assert.equal((await pg.query('select * from service_icon_assets')).rows.length,1);
  await pg.query("update service_definitions set icon_key=null,icon_asset_id=$1 where name='Plumbing'",[id]);
  await assert.rejects(pg.query("update service_definitions set icon_key='water' where name='Plumbing'"),/check constraint/);
  await assert.rejects(pg.query("update service_definitions set icon_asset_id='33333333-3333-4333-8333-333333333333' where name='Plumbing'"),/available uploaded icon/);
  await assert.rejects(pg.query("insert into storage.objects values('service-icons','tamper.png')"),/row-level security/);
  await pg.query("insert into storage.objects values('unrelated-bucket','allowed.png')");
  await pg.exec('reset role');await pg.query("insert into storage.objects values('service-icons','existing.png')");
  await pg.exec('set role authenticated');
  assert.equal((await pg.query("select * from storage.objects where bucket_id='service-icons'")).rows.length,0);
  await pg.query("delete from storage.objects where bucket_id='service-icons'");
  await pg.query("select set_config('request.jwt.claims','{}',false)");
  assert.equal((await pg.query('select * from service_icon_assets')).rows.length,0);
  await pg.query("update service_definitions set icon_asset_id=null where name='Plumbing'");
  await pg.exec('reset role;set role anon');
  assert.equal((await pg.query("select icon_asset_id from service_search_catalog() where name='Plumbing'")).rows[0].icon_asset_id,id);
  await assert.rejects(pg.query('select * from service_icon_assets'),/permission denied/);
  await assert.rejects(pg.query("insert into storage.objects values('service-icons','anonymous.png')"),/row-level security/);
  await pg.exec('reset role');
  assert.equal((await pg.query("select count(*)::int n from storage.objects where bucket_id='service-icons'")).rows[0].n,1);
 } finally {await pg.close();}
});
