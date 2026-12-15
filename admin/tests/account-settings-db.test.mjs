import test from 'node:test';
import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
import {PGlite} from '@electric-sql/pglite';

test('account SQL keeps NIN private, profile changes owner-scoped, and deletion server-only',async()=>{
 const pg=new PGlite(),q=(sql,args=[])=>pg.query(sql,args);
 const alice='11111111-1111-4111-8111-111111111111',bob='22222222-2222-4222-8222-222222222222';
 const user=async(id)=>{await pg.exec('reset role;set role authenticated');await q("select set_config('request.jwt.claim.sub',$1,false),set_config('request.jwt.claim.role','authenticated',false)",[id]);};
 try {
  await pg.exec(`create role anon;create role authenticated;create role service_role bypassrls;create schema auth;
  create table auth.users(id uuid primary key,email text);
  create function auth.uid() returns uuid language sql stable as $$select nullif(current_setting('request.jwt.claim.sub',true),'')::uuid$$;
  create function auth.role() returns text language sql stable as $$select current_setting('request.jwt.claim.role',true)$$;
  grant usage on schema auth to anon,authenticated,service_role;
  create schema storage;create table storage.buckets(id text primary key,name text,public boolean,file_size_limit bigint,allowed_mime_types text[]);
  create table storage.objects(id uuid default gen_random_uuid(),bucket_id text,name text,primary key(bucket_id,name));alter table storage.objects enable row level security;
  create function storage.foldername(text) returns text[] language sql immutable as $$select string_to_array($1,'/')$$;
  grant usage on schema storage to authenticated;grant select,insert,delete on storage.objects to authenticated;
  create table users(auth_user_id uuid,full_name text,phone text,email text,avatar_emoji text);
  create function ensure_my_profile() returns void language sql as $$select$$;
  create table arrival_routes(owner_id uuid);create table arrival_invitations(owner_id uuid);create table chat_devices(user_id uuid,active boolean);
  create table privacy_preferences(user_id uuid,document_ai_consent boolean,marketing_consent boolean);
  create table data_subject_requests(user_id uuid,kind text,detail text);`);
  await pg.exec(await readFile(new URL('../../supabase/migrations/20261210002000_account_settings.sql',import.meta.url),'utf8'));
  await q("insert into auth.users values($1,'alice@example.invalid'),($2,'bob@example.invalid')",[alice,bob]);
  await q("insert into users values($1,'Alice','','alice@example.invalid',''),($2,'Bob','','bob@example.invalid','')",[alice,bob]);
  await q("insert into account_identity_private values($1,'encrypted','9012','SUBMITTED',now())",[alice]);
  await user(alice);await q("select update_my_contact('Alice Updated','+256700123456')");
  const details=(await q('select my_account_details() d')).rows[0].d;assert.equal(details.nin_last4,'9012');assert(!JSON.stringify(details).includes('encrypted'));assert.equal(details.identity_status,'SUBMITTED');
  await assert.rejects(q('select * from account_identity_private'),/permission denied/);
  await assert.rejects(q('select finalize_account_deletion($1)',[alice]),/permission denied/);
  const ownPath=alice+'/aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa.jpg';await q("insert into storage.objects(bucket_id,name) values('profile-photos',$1)",[ownPath]);await q('select set_my_profile_photo($1)',[ownPath]);
  await user(bob);assert.equal((await q('select my_account_details() d')).rows[0].d.nin_last4,'');assert.equal((await q('select * from storage.objects')).rows.length,0);
  await assert.rejects(q('select set_my_profile_photo($1)',[ownPath]),/Invalid/);
  await assert.rejects(q("insert into storage.objects(bucket_id,name) values('profile-photos',$1)",[alice+'/other.jpg']),/row-level/);
  await pg.exec('reset role');assert.equal((await q('select full_name from users where auth_user_id=$1',[bob])).rows[0].full_name,'Bob');
  await pg.exec("select set_config('request.jwt.claim.role','service_role',false)");await q('select finalize_account_deletion($1)',[alice]);
  assert.equal((await q('select count(*) n from account_identity_private where user_id=$1',[alice])).rows[0].n,0);
  assert.equal((await q('select full_name from users where auth_user_id=$1',[alice])).rows[0].full_name,'Deleted account');
  await user(alice);await assert.rejects(q('select my_account_details()'),/Sign in/);
  // Production has not received the independent encrypted-chat migration.
  await pg.exec("reset role;drop table chat_devices;select set_config('request.jwt.claim.role','service_role',false)");
  await q('select finalize_account_deletion($1)',[bob]);
  assert.equal((await q('select full_name from users where auth_user_id=$1',[bob])).rows[0].full_name,'Deleted account');
 } finally {await pg.close();}
});
