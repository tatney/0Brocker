import test from 'node:test';
import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
import {PGlite} from '@electric-sql/pglite';
test('registration claims usernames atomically, validates profile and keeps personal details private',async()=>{
 const pg=new PGlite();const a='11111111-1111-4111-8111-111111111111',b='22222222-2222-4222-8222-222222222222';
 const profile={firstName:'Test',lastName:'Person',username:'Hive_QA',dateOfBirth:'1998-03-02',gender:'Female',locationPreferences:['Kampala','Entebbe']};
 const insert=(id,p)=>pg.query('insert into auth.users(id,email,raw_user_meta_data) values($1,$2,$3)',[id,'test@example.invalid',JSON.stringify({signup_profile:p})]);
 try{
 await pg.exec(`create role anon;create role authenticated;create role service_role;create schema auth;
 create table auth.users(id uuid primary key,email text,raw_user_meta_data jsonb default '{}'::jsonb);
 create function auth.uid() returns uuid language sql as $$select nullif(current_setting('request.jwt.claim.sub',true),'')::uuid$$;
 grant usage on schema auth to authenticated;
 create table public.users(id bigint generated always as identity,auth_user_id uuid unique,full_name text,phone text,email text);
 create table account_personal_details(user_id uuid primary key references auth.users,details jsonb not null,updated_at timestamptz default now());
 alter table account_personal_details enable row level security;revoke all on account_personal_details from anon,authenticated;
 create table account_deletions(user_id uuid primary key,completed_at timestamptz);`);
 await pg.exec(await readFile(new URL('../../supabase/migrations/20261215000000_registration_profiles.sql',import.meta.url),'utf8'));
 await insert(a,profile);
 assert.equal((await pg.query('select username from account_usernames')).rows[0].username,'hive_qa');
 await assert.rejects(insert(b,{...profile,username:'HIVE_QA'}),/unique/);
 await assert.rejects(insert(b,{...profile,username:'other',dateOfBirth:'2099-01-01'}),/birth/);
 await assert.rejects(insert(b,{...profile,username:'other',locationPreferences:[null]}),/area/);
 await pg.exec('set role anon');assert.equal((await pg.query("select registration_username_available('HIVE_QA') available")).rows[0].available,false);
 await assert.rejects(pg.query('select * from account_usernames'),/permission denied/);
 await assert.rejects(pg.query('select * from account_personal_details'),/permission denied/);
 await pg.exec('reset role');await pg.query("select set_config('request.jwt.claim.sub',$1,false)",[a]);
 assert.equal((await pg.query('select ensure_my_profile() p')).rows[0].p.full_name,'Test Person');
 await pg.query("update account_personal_details set details=jsonb_set(details,'{username}','\"stolen\"') where user_id=$1",[a]);
 assert.equal((await pg.query('select details from account_personal_details')).rows[0].details.username,'hive_qa');
 await pg.query('insert into account_deletions(user_id) values($1)',[a]);await pg.query('update account_deletions set completed_at=now() where user_id=$1',[a]);
 assert.equal((await pg.query('select count(*)::int n from account_usernames')).rows[0].n,0);
 assert.equal((await pg.query('select raw_user_meta_data from auth.users where id=$1',[a])).rows[0].raw_user_meta_data.signup_profile,undefined);
 }finally{await pg.close();}
});
