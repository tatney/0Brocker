import test from 'node:test';
import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
import {PGlite} from '@electric-sql/pglite';

test('atomic budgets, private storage, read-only guards and extraction leases',async()=>{
 const pg=new PGlite(),q=(s,p=[])=>pg.query(s,p);
 const alice='11111111-1111-4111-8111-111111111111',bob='22222222-2222-4222-8222-222222222222';
 try {
  await pg.exec(`create role anon;create role authenticated;create role service_role;create role authenticator;
   create schema auth;create function auth.uid() returns uuid language sql stable as $$select nullif(current_setting('request.jwt.claim.sub',true),'')::uuid$$;
   create function public.verification_ai_consent(uuid) returns boolean language sql as $$select current_setting('test.consent',true)='yes'$$;
   grant usage on schema auth to anon,authenticated,service_role;`);
  await pg.exec(await readFile(new URL('../../supabase/migrations/20261218000000_request_budgets.sql',import.meta.url),'utf8'));
  const reserve=async(subject='alice')=>(await q("select hive_private.reserve_budget($1,'test',3,60) ok",[subject])).rows[0].ok;
  assert.deepEqual(await Promise.all(Array.from({length:8},()=>reserve())),[true,true,true,false,false,false,false,false]);
  assert.equal(await reserve('bob'),true);
  await pg.exec("update hive_private.request_budgets set started_at=now()-interval '2 minutes' where subject='alice'");
  assert.equal(await reserve(),true);
  await pg.exec('set role authenticated');await q("select set_config('request.jwt.claim.sub',$1,false)",[alice]);
  await assert.rejects(q('select * from hive_private.request_budgets'),/permission denied/);
  await assert.rejects(q("select hive_private.reserve_budget('alice','test',100,1)"),/permission denied/);
  await assert.rejects(q("select reserve_edge_budget($1,'icon-upload')",[alice]),/permission denied/);
  await pg.exec("begin read only;select set_config('request.method','GET',true);select hive_private.guard_request();rollback");
  await pg.exec("select set_config('test.consent','no',false)");
  await assert.rejects(q('select reserve_verification_extraction($1,$2)',[alice,'a'.repeat(64)]),/denied/);
  await pg.exec("select set_config('test.consent','yes',false)");
  const extract=async(hash='a')=>(await q('select reserve_verification_extraction($1,$2) r',[alice,hash.repeat(64)])).rows[0].r;
  assert.equal((await extract()).allowed,true);
  assert.equal((await extract('b')).allowed,false,'lease blocks concurrent distinct work');
  await pg.exec("reset role;update hive_private.extraction_leases set busy_until=now()-interval '1 second';set role authenticated");
  assert.equal((await extract()).allowed,false,'same document deduplicated after busy interval');
  assert.equal((await extract('b')).allowed,true);
  await q("select set_config('request.jwt.claim.sub',$1,false)",[bob]);assert.equal((await extract()).allowed,true,'accounts isolated');
  await pg.exec('reset role;set role service_role');
  const results=await Promise.all(Array.from({length:14},()=>q("select reserve_edge_budget($1,'icon-upload') r",[alice])));
  assert.equal(results.filter(r=>r.rows[0].r.allowed).length,10);
  await assert.rejects(q("select reserve_edge_budget($1,'arbitrary')",[alice]),/Unknown/);
  await pg.exec('reset role;set role anon');
  await assert.rejects(q('select reserve_verification_extraction($1,$2)',[alice,'a'.repeat(64)]),/permission denied/);
 }finally{await pg.close();}
});
