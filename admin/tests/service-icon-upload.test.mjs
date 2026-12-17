import test from 'node:test';
import assert from 'node:assert/strict';
import {deflateSync,inflateSync} from 'node:zlib';
import {canonicalIconPng} from '../../supabase/functions/service-icon-upload/png.ts';
import {handleServiceIconUpload} from '../../supabase/functions/service-icon-upload/handler.ts';

const userId='11111111-1111-4111-8111-111111111111';
function chunk(type,data=Buffer.alloc(0)) {
 const result=Buffer.alloc(data.length+12);result.writeUInt32BE(data.length);result.write(type,4);data.copy(result,8);
 let crc=0xffffffff;for(const b of result.subarray(4,-4)){crc^=b;for(let i=0;i<8;i++)crc=(crc>>>1)^((crc&1)?0xedb88320:0);}
 result.writeUInt32BE((crc^0xffffffff)>>>0,result.length-4);return result;
}
function png({width=128,metadata=true,pixelBytes=128*(1+128*4),trailing=false}={}) {
 const header=Buffer.alloc(13);header.writeUInt32BE(width);header.writeUInt32BE(128,4);header[8]=8;header[9]=6;
 return Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),chunk('IHDR',header),...(metadata?[chunk('tEXt',Buffer.from('GPS and private metadata'))]:[]),chunk('IDAT',Buffer.concat([deflateSync(Buffer.alloc(pixelBytes)),...(trailing?[Buffer.from('private trailing data')]:[])])),chunk('IEND')]);
}
test('server icon canonicalization strips metadata, rejects trailing data and bounds decoding',async()=>{
 const clean=Buffer.from(await canonicalIconPng(png()));
 assert.equal(clean.includes(Buffer.from('GPS and private metadata')),false);
 assert.equal(clean.includes(Buffer.from('private trailing data')),false);
 const types=[];for(let p=8;p<clean.length;){const n=clean.readUInt32BE(p);const type=clean.toString('ascii',p+4,p+8);types.push(type);if(type==='IDAT')assert.equal(inflateSync(clean.subarray(p+8,p+8+n)).length,128*(1+128*4));p+=n+12;}
 assert.deepEqual(types,['IHDR','IDAT','IEND']);
 for(const data of [png({trailing:true}),png({width:8192}),png({pixelBytes:1000000}),png().subarray(0,40),Buffer.from('<svg onload="alert(1)"/>')])await assert.rejects(canonicalIconPng(data));
 const corrupt=png();corrupt[corrupt.length-1]^=1;await assert.rejects(canonicalIconPng(corrupt));
});
function fixture({role='admin',identityStatus=200,uploadFails=false,publishLost=false,recent=0,pendingAge=null}={}) {
 const calls=[],assets=pendingAge===null?[]:[{id:'22222222-2222-4222-8222-222222222222',published:false,created_at:new Date(Date.now()-pendingAge).toISOString()}];
 const env={SUPABASE_URL:'https://example.invalid',SUPABASE_ANON_KEY:'public-test-key',SUPABASE_SERVICE_ROLE_KEY:'private-server-only-key'};
 const fetcher=async(url,options={})=>{
  calls.push({url,options});
  if(url.endsWith('/auth/v1/user'))return Response.json({id:userId,app_metadata:{role},user_metadata:{role:'admin'}},{status:identityStatus});
  assert.equal(options.headers.Authorization,'Bearer '+env.SUPABASE_SERVICE_ROLE_KEY);
  if(url.endsWith('/rpc/reserve_edge_budget'))return Response.json({allowed:recent<10,retry_after:60});
  if(url.includes('image_hash=eq.'))return Response.json(assets);
  if(url.includes('created_by=eq.'))return Response.json(Array.from({length:recent},()=>({id:'recent'})));
  if(url.endsWith('/rest/v1/service_icon_assets')&&options.method==='POST'){assets.push(JSON.parse(options.body));return Response.json(null,{status:201});}
  if(url.includes('/storage/v1/object/service-icons/')&&options.method==='POST'){
   assert.equal(Buffer.from(options.body).includes(Buffer.from('GPS and private metadata')),false);
   return Response.json({}, {status:uploadFails?503:200});
  }
  if(url.includes('/rest/v1/service_icon_assets?id=eq.')&&options.method==='PATCH'){assets[0].published=true;if(publishLost)throw Error('Response lost');return Response.json(assets);}
  if(url.includes('/rest/v1/service_icon_assets?id=eq.')&&!options.method)return Response.json(assets);
  if(options.method==='DELETE'){if(url.includes('/rest/')){const removed=[...assets];assets.length=0;return Response.json(removed);}return Response.json({});}
  throw Error('Unexpected call');
 };
 const request=(body={label:'Uploaded drop',png:png().toString('base64')},auth=true)=>new Request('https://example.invalid/functions/v1/service-icon-upload',{method:'POST',headers:auth?{Authorization:'Bearer caller'}:{},body:JSON.stringify(body)});
 return {calls,assets,request,serve:req=>handleServiceIconUpload(req,{env:k=>env[k],fetcher})};
}
test('icon upload authenticates admin role, validates bytes and publishes only after storage succeeds',async()=>{
 const f=fixture();const response=await f.serve(f.request());assert.equal(response.status,201);const body=await response.json();
 assert.match(body.id,/^[0-9a-f-]{36}$/);assert.equal(body.label,'Uploaded drop');assert.equal(f.assets[0].published,true);
 assert.equal(JSON.stringify(body).includes('private-server-only-key'),false);
 assert.equal(f.calls.filter(c=>c.options.method==='POST'&&c.url.includes('/storage/')).length,1);
 assert.equal((await f.serve(f.request())).status,200);
 assert.equal(f.calls.filter(c=>c.options.method==='POST'&&c.url.includes('/storage/')).length,1,'identical image reused');
});
test('unauthenticated, forged-admin, oversized and invalid image requests cannot write storage',async()=>{
 for(const [config,make,status] of [[{},f=>f.request({},false),401],[{role:'user'},f=>f.request(),403],[{identityStatus:401},f=>f.request(),401],[{},f=>f.request({label:'Bad',png:Buffer.from('<svg/>').toString('base64')}),400],[{},f=>f.request({label:'Huge',png:'a'.repeat(200000)}),413],[{recent:10},f=>f.request(),429]]){
  const f=fixture(config);assert.equal((await f.serve(make(f))).status,status);assert.equal(f.calls.some(c=>c.options.method==='POST'&&!c.url.endsWith('/rpc/reserve_edge_budget')),false);
 }
 const f=fixture();const preflight=await f.serve(new Request('https://example.invalid',{method:'OPTIONS'}));assert.equal(preflight.status,204);assert.equal(f.calls.length,0);
});
test('failed storage upload is cleaned up; a lost publish response never deletes a published image',async()=>{
 const failed=fixture({uploadFails:true});assert.equal((await failed.serve(failed.request())).status,502);assert.equal(failed.assets.length,0);
 assert.ok(failed.calls.some(c=>c.options.method==='DELETE'&&c.url.includes('/storage/')));
 const lost=fixture({publishLost:true});assert.equal((await lost.serve(lost.request())).status,502);assert.equal(lost.assets[0].published,true);
 assert.equal(lost.calls.some(c=>c.options.method==='DELETE'),false);assert.equal((await lost.serve(lost.request())).status,200);
});

test('recent reservations remain protected and abandoned uploads can be retried after a worker crash',async()=>{
 const recent=fixture({pendingAge:10000});assert.equal((await recent.serve(recent.request())).status,409);assert.equal(recent.calls.some(c=>c.options.method==='DELETE'),false);
 const stale=fixture({pendingAge:10*60000});const response=await stale.serve(stale.request());assert.equal(response.status,201);
 assert.notEqual((await response.json()).id,'22222222-2222-4222-8222-222222222222');assert.equal(stale.assets[0].published,true);
 assert.ok(stale.calls.some(c=>c.options.method==='DELETE'&&c.url.includes('published=eq.false&created_at=lt.')));
});
