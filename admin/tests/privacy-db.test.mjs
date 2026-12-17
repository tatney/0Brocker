import test from 'node:test';
import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
import {PGlite} from '@electric-sql/pglite';

test('privacy choices, rights requests and exports are private, auditable and fail closed while notice is draft',async()=>{
 const pg=new PGlite();
 const alice='11111111-1111-4111-8111-111111111111',bob='22222222-2222-4222-8222-222222222222';
 const q=(sql,args=[])=>pg.query(sql,args);
 const user=async(id,admin=false)=>{await pg.exec('reset role;set role authenticated');await q("select set_config('request.jwt.claim.sub',$1,false),set_config('request.jwt.claims',$2,false)",[id,JSON.stringify(admin?{app_metadata:{role:'admin'}}:{})]);};
 try{
  await pg.exec(`create role anon;create role authenticated;create role service_role bypassrls;create schema auth;create table auth.users(id uuid primary key,email text);create function auth.uid() returns uuid language sql stable as $$select nullif(current_setting('request.jwt.claim.sub',true),'')::uuid$$;create function auth.jwt() returns jsonb language sql stable as $$select coalesce(nullif(current_setting('request.jwt.claims',true),''),'{}')::jsonb$$;grant usage on schema auth to anon,authenticated,service_role;`);
  await pg.exec('alter default privileges in schema public grant execute on functions to anon;');
  for(const f of ['20260101000000_initial_schema.sql','20261012000000_verification_workflow.sql','20261013000000_marketplace_workflows.sql','20261014000000_native_marketplace.sql','20261204000000_encrypted_chat_and_calls.sql','20261205000000_privacy_controls.sql']){
   await pg.exec((await readFile(new URL('../../supabase/migrations/'+f,import.meta.url),'utf8')).replace('create extension if not exists "pgcrypto";',''));
   if(f.startsWith('202601'))await pg.exec('grant select,insert,update,delete on all tables in schema public to anon,authenticated;');
  }
  await q("insert into auth.users(id,email) values($1,'alice@example.invalid'),($2,'bob@example.invalid')",[alice,bob]);
  await pg.exec('set role anon');
  await assert.rejects(q('select export_my_personal_data()'),/permission denied/);
  await assert.rejects(q("select submit_privacy_request('ERASURE','')"),/permission denied/);
  await user(alice);await q('select ensure_my_profile()');
  await assert.rejects(q("select set_privacy_choice('DOCUMENT_AI',true,'2026-12-03-draft')"),/complete privacy notice/);
  await q("select set_privacy_choice('DOCUMENT_AI',false,'2026-12-03-draft')");
  await assert.rejects(q("select set_privacy_choice('INVALID',false,'2026-12-03-draft')"),/Valid purpose/);
  await assert.rejects(q("select set_privacy_choice(null,false,'2026-12-03-draft')"),/Valid purpose/);
  const request=(await q("select submit_privacy_request('ERASURE','Please review deletion') id")).rows[0].id;
  assert.equal((await q("select submit_privacy_request('ERASURE','retry') id")).rows[0].id,request);
  const record=(await q('select * from data_subject_requests')).rows[0];
  assert.equal(record.status,'RECEIVED');assert.ok(Date.parse(record.due_at)>Date.parse(record.created_at));
  await assert.rejects(q("update data_subject_requests set status='COMPLETED'"),/permission denied/);
  await assert.rejects(q('delete from privacy_consent_events'),/permission denied/);
  await user(bob);await q('select ensure_my_profile()');
  assert.equal((await q('select * from data_subject_requests')).rows.length,0);
  assert.equal((await q('select * from privacy_consent_events')).rows.length,0);
  await assert.rejects(q("select review_privacy_request($1,'IN_REVIEW','Looking into it')",[request]),/reviewer/);
  const exported=(await q('select export_my_personal_data() data')).rows[0].data;
  assert.equal(exported.users.length,1);assert.equal(exported.users[0].email,'bob@example.invalid');
  assert.equal(JSON.stringify(exported).includes('alice@example.invalid'),false);
  assert.equal(exported.data_subject_requests.length,0);
  await user(bob,true);
  assert.equal((await q('select * from data_subject_requests')).rows.length,1);
  await q("select review_privacy_request($1,'IN_REVIEW','Operator is reviewing the request')",[request]);
  await assert.rejects(q("select review_privacy_request($1,'COMPLETED','Pretend account deleted')",[request]),/Review status/);
  await assert.rejects(q("select review_privacy_request($1,null,'Invalid status')",[request]),/Review status/);
  await user(alice);
  assert.equal((await q('select * from data_subject_requests')).rows[0].status,'IN_REVIEW');
  assert.equal((await q('select export_my_personal_data() data')).rows[0].data.privacy_consent_events.length,1);
 }finally{await pg.close();}
});
