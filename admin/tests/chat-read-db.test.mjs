import test from 'node:test';
import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
import {PGlite} from '@electric-sql/pglite';

test('conversation unread counts and read cursors are private to each participant',async()=>{
 const pg=new PGlite();const customer='11111111-1111-4111-8111-111111111111',owner='22222222-2222-4222-8222-222222222222',stranger='33333333-3333-4333-8333-333333333333';
 const q=(sql,args=[])=>pg.query(sql,args);
 const user=async id=>{await pg.exec('reset role;set role authenticated');await q("select set_config('request.jwt.claim.sub',$1,false),set_config('request.jwt.claims','{}',false)",[id]);};
 try {
  await pg.exec(`create role anon;create role authenticated;create role service_role bypassrls;create schema auth;create table auth.users(id uuid primary key,email text);create function auth.uid() returns uuid language sql stable as $$select nullif(current_setting('request.jwt.claim.sub',true),'')::uuid$$;create function auth.jwt() returns jsonb language sql stable as $$select coalesce(nullif(current_setting('request.jwt.claims',true),''),'{}')::jsonb$$;grant usage on schema auth to anon,authenticated,service_role;`);
  await pg.exec('alter default privileges in schema public grant execute on functions to anon;');
  for(const f of ['20260101000000_initial_schema.sql','20261012000000_verification_workflow.sql','20261013000000_marketplace_workflows.sql','20261014000000_native_marketplace.sql','20261128001000_conversation_read_tracking.sql','20261128002000_private_chat_rpc_permissions.sql']) {
   await pg.exec((await readFile(new URL('../../supabase/migrations/'+f,import.meta.url),'utf8')).replace('create extension if not exists "pgcrypto";',''));
   if(f.startsWith('202601'))await pg.exec('grant select,insert,update,delete on all tables in schema public to anon,authenticated;');
  }
  await pg.exec('set role anon');
  await assert.rejects(q('select my_conversations()'),/permission denied/);
  await assert.rejects(q('select mark_conversation_read(1,1)'),/permission denied/);
  await pg.exec('reset role');
  for(const id of [customer,owner,stranger])await q('insert into auth.users(id) values($1)',[id]);
  const chat=(await q("insert into conversations(customer_id,owner_id,name) values($1,$2,'Private test') returning id",[customer,owner])).rows[0].id;
  const unread=async()=>Number((await q('select my_conversations() c')).rows[0].c.unread_count);
  await user(customer);await q("select send_conversation_message($1,'First message')",[chat]);assert.equal(await unread(),0);
  await user(owner);assert.equal(await unread(),1);
  let through=(await q('select max(id) id from messages where conversation_id=$1',[chat])).rows[0].id;
  await q('select mark_conversation_read($1,$2)',[chat,through]);assert.equal(await unread(),0);
  await user(customer);await q("select send_conversation_message($1,'Second message')",[chat]);
  await user(owner);assert.equal(await unread(),1);
  await q('select mark_conversation_read($1,$2)',[chat,through]);assert.equal(await unread(),1);
  await q('select mark_conversation_read($1,9223372036854775807)',[chat]);assert.equal(await unread(),0);
  await user(customer);await q("select send_conversation_message($1,'Third message remains unread')",[chat]);
  await user(owner);assert.equal(await unread(),1);await q("select send_conversation_message($1,'Owner reply')",[chat]);
  await user(customer);assert.equal(await unread(),1);
  await user(stranger);assert.equal((await q('select my_conversations() c')).rows.length,0);assert.equal((await q('select * from conversation_reads')).rows.length,0);
  await assert.rejects(q('select mark_conversation_read($1,999)',[chat]),/Participant/);
  await assert.rejects(q('insert into conversation_reads values($1,$2,999)',[chat,stranger]),/permission denied/);
  await user(owner);assert.equal(await unread(),1);
 }finally{await pg.close();}
});
