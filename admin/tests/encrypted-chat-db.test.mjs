import test from 'node:test';
import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
import {PGlite} from '@electric-sql/pglite';

test('encrypted chat and calls enforce participant, device and call-state boundaries',async()=>{
 const pg=new PGlite();
 const alice='11111111-1111-4111-8111-111111111111',bob='22222222-2222-4222-8222-222222222222',stranger='33333333-3333-4333-8333-333333333333';
 const q=(sql,args=[])=>pg.query(sql,args);
 const user=async id=>{await pg.exec('reset role;set role authenticated');await q("select set_config('request.jwt.claim.sub',$1,false)",[id]);};
 const da='a'.repeat(64),db='b'.repeat(64),dc='c'.repeat(64);
 function envelope(sender,device,purpose='message',nonce='44444444-4444-4444-8444-444444444444',conversation=1,packets={[da]:'x'.repeat(100),[db]:'y'.repeat(100)}) {
  return JSON.stringify({payload:JSON.stringify({v:1,conversation,purpose,sender,device,nonce,packets}),signature:'s'.repeat(88)});
 }
 try {
  await pg.exec(`create role anon;create role authenticated;create role service_role bypassrls;create schema auth;create table auth.users(id uuid primary key,email text);create function auth.uid() returns uuid language sql stable as $$select nullif(current_setting('request.jwt.claim.sub',true),'')::uuid$$;create function auth.jwt() returns jsonb language sql stable as $$select coalesce(nullif(current_setting('request.jwt.claims',true),''),'{}')::jsonb$$;grant usage on schema auth to anon,authenticated,service_role;`);
  await pg.exec('alter default privileges in schema public grant execute on functions to anon;');
  for(const f of ['20260101000000_initial_schema.sql','20261012000000_verification_workflow.sql','20261013000000_marketplace_workflows.sql','20261014000000_native_marketplace.sql','20261128001000_conversation_read_tracking.sql','20261128002000_private_chat_rpc_permissions.sql','20261204000000_encrypted_chat_and_calls.sql']) {
   await pg.exec((await readFile(new URL('../../supabase/migrations/'+f,import.meta.url),'utf8')).replace('create extension if not exists "pgcrypto";',''));
   if(f.startsWith('202601'))await pg.exec('grant select,insert,update,delete on all tables in schema public to anon,authenticated;');
  }
  for(const id of [alice,bob,stranger])await q('insert into auth.users(id) values($1)',[id]);
  await q("insert into conversations(customer_id,owner_id,name) values($1,$2,'Private')",[alice,bob]);
  await pg.exec('set role anon');
  for(const sql of ['select my_voice_calls()','select conversation_devices(1)',"select register_chat_device('x','y')"])await assert.rejects(q(sql),/permission denied/);
  await user(alice);await q('select register_chat_device($1,$2)',[da,'public a'.repeat(10)]);
  await assert.rejects(q('select send_encrypted_message(1,$1)',[envelope(alice,da)]),/Both participants/);
  await user(bob);await q('select register_chat_device($1,$2)',[db,'public b'.repeat(10)]);
  await user(stranger);
  await assert.rejects(q('select conversation_devices(1)'),/Participant/);
  await assert.rejects(q('select send_encrypted_message(1,$1)',[envelope(stranger,dc)]),/Participant/);
  await user(alice);
  assert.equal((await q('select * from conversation_devices(1)')).rows.length,2);
  await assert.rejects(q('select register_chat_device($1,$2)',[da,'replacement'.repeat(10)]),/changed/);
  await assert.rejects(q("select send_conversation_message(1,'plaintext')"),/end-to-end/);
  await assert.rejects(q("insert into messages(conversation_id,sender,text) values(1,'me','plaintext')"),/permission denied/);
  await assert.rejects(q('select send_encrypted_message(1,$1)',[envelope(bob,db)]),/Invalid/);
  await assert.rejects(q('select send_encrypted_message(1,$1)',[envelope(alice,da,'message',undefined,1,{[da]:'x'.repeat(100)})]),/Device list/);
  const body=envelope(alice,da);
  await q('select send_encrypted_message(1,$1)',[body]);await q('select send_encrypted_message(1,$1)',[body]);
  assert.equal((await q('select * from messages')).rows.length,1);
  assert.equal((await q('select last_message from conversations')).rows[0].last_message,'Encrypted message');
  const callId='55555555-5555-4555-8555-555555555555';
  await q('select start_voice_call($1,1,$2)',[callId,envelope(alice,da,'call:'+callId)]);
  await assert.rejects(q('select answer_voice_call($1,true)',[callId]),/cannot be answered/);
  await user(stranger);assert.equal((await q('select * from voice_calls')).rows.length,0);
  await assert.rejects(q('select answer_voice_call($1,true)',[callId]),/cannot be answered/);
  await user(bob);await q('select answer_voice_call($1,true)',[callId]);
  assert.equal((await q('select * from my_voice_calls()')).rows[0].status,'ACCEPTED');
  await assert.rejects(q('select answer_voice_call($1,true)',[callId]),/cannot be answered/);
  await q('select end_voice_call($1)',[callId]);
  assert.equal((await q('select * from my_voice_calls()')).rows[0].status,'ENDED');
  const secondCall='66666666-6666-4666-8666-666666666666';
  await user(alice);await q('select start_voice_call($1,1,$2)',[secondCall,envelope(alice,da,'call:'+secondCall)]);
  await user(bob);await q('select answer_voice_call($1,true)',[secondCall]);
  await q('select revoke_chat_device($1)',[db]);
  assert.equal((await q('select status from voice_calls where id=$1',[secondCall])).rows[0].status,'ENDED');
  await assert.rejects(q('select register_chat_device($1,$2)',[db,'public b'.repeat(10)]),/revoked/);
  await user(alice);await assert.rejects(q('select send_encrypted_message(1,$1)',[body]),/Both participants/);
 } finally {await pg.close();}
});
