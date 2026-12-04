import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import { PGlite } from '@electric-sql/pglite';

test('service catalogue publishes active definitions and restricts writes to admins', async () => {
 const pg = new PGlite();
 try {
  await pg.exec(`create role anon; create role authenticated; create schema auth;
   create function auth.jwt() returns jsonb language sql stable as $$select coalesce(nullif(current_setting('request.jwt.claims',true),''),'{}')::jsonb$$;
   grant usage on schema auth to authenticated;
   grant execute on function auth.jwt() to authenticated;`);
  await pg.exec(await readFile(new URL('../../supabase/migrations/20261203000000_service_search_catalogue.sql',import.meta.url),'utf8'));
  await pg.exec(await readFile(new URL('../../supabase/migrations/20261206000000_service_icons.sql',import.meta.url),'utf8'));
  await pg.exec('set role anon');
  assert.equal((await pg.query('select * from service_search_catalog()')).rows.length,16);
  await assert.rejects(pg.query("insert into service_definitions(name,category,keywords) values('Test','PLUMBING',array['basin'])"),/permission denied/);
  await pg.exec('reset role; set role authenticated');
  assert.equal((await pg.query('select * from service_definitions')).rows.length,0);
  await assert.rejects(pg.query("insert into service_definitions(name,category,keywords) values('Test','PLUMBING',array['basin'])"),/row-level security/);
  await pg.query("select set_config('request.jwt.claims',$1,false)",[JSON.stringify({app_metadata:{role:'admin'}})]);
  await pg.query("insert into service_definitions(name,category,keywords,icon_key) values('Drain unblocking','PLUMBING',array['blocked basin'],'water')");
  assert.equal((await pg.query('select * from service_definitions')).rows.length,17);
  await assert.rejects(pg.query("insert into service_definitions(name,category,keywords) values('Invalid','OTHER',array['test'])"),/check constraint/);
  await assert.rejects(pg.query("update service_definitions set icon_key='https://example.invalid/icon.svg' where name='Drain unblocking'"),/check constraint/);
  await pg.exec('reset role; set role anon');
  assert.equal((await pg.query("select icon_key from service_search_catalog() where name='Drain unblocking'")).rows[0].icon_key,'water');
  assert.equal((await pg.query("select icon_key from service_search_catalog() where name='Electrical'")).rows[0].icon_key,null);
  await pg.exec('reset role; set role authenticated');
  await pg.query("select set_config('request.jwt.claims','{}',false)");
  await pg.query("update service_definitions set icon_key='bolt' where name='Drain unblocking'");
  // RLS can silently filter updates: public output must remain unchanged.
  await pg.exec('reset role; set role anon');
  assert.equal((await pg.query("select icon_key from service_search_catalog() where name='Drain unblocking'")).rows[0].icon_key,'water');
  await pg.exec('reset role; set role authenticated');
  await pg.query("select set_config('request.jwt.claims',$1,false)",[JSON.stringify({app_metadata:{role:'admin'}})]);
  await pg.query("update service_definitions set active=false where name='Drain unblocking'");
  await pg.exec('reset role; set role anon');
  assert.equal((await pg.query('select * from service_search_catalog()')).rows.length,16);
 } finally { await pg.close(); }
});
