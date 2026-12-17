import {test} from 'node:test';
import assert from 'node:assert/strict';
import {hasMapCoordinates,osmEmbedUrl} from '../src/lib/maps.js';
test('map coverage rejects unknown, non-finite and out-of-range coordinates',()=>{
  for(const value of [{lat:null,lng:null},{lat:0,lng:0},{lat:91,lng:32},{lat:NaN,lng:32},{lat:'0.3',lng:32}])assert.equal(hasMapCoordinates(value),false);
  assert.equal(hasMapCoordinates({lat:0,lng:32}),true);
});
test('embedded map preserves the real marker coordinates and uses a fixed provider origin',()=>{
  const url=new URL(osmEmbedUrl({lat:.3476,lng:32.5825}));
  assert.equal(url.origin,'https://www.openstreetmap.org');
  assert.equal(url.searchParams.get('marker'),'0.3476,32.5825');
  assert.throws(()=>osmEmbedUrl({lat:999,lng:0}));
});
