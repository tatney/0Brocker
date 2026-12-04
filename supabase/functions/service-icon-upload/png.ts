const signature=new Uint8Array([137,80,78,71,13,10,26,10]);
export const MAX_ICON_BYTES=131072;
function crc32(bytes:Uint8Array) {
 let crc=0xffffffff;
 for(const byte of bytes){crc^=byte;for(let i=0;i<8;i++)crc=(crc>>>1)^((crc&1)?0xedb88320:0);}
 return (crc^0xffffffff)>>>0;
}
function chunk(type:string,data:Uint8Array) {
 const result=new Uint8Array(data.length+12),view=new DataView(result.buffer);
 view.setUint32(0,data.length);result.set(Array.from(type,c=>c.charCodeAt(0)),4);result.set(data,8);
 view.setUint32(result.length-4,crc32(result.subarray(4,result.length-4)));return result;
}
/** Accept a small, non-interlaced RGB/RGBA PNG and remove every ancillary chunk. */
export async function canonicalIconPng(bytes:Uint8Array):Promise<Uint8Array<ArrayBuffer>> {
 if(bytes.length<45||bytes.length>MAX_ICON_BYTES||signature.some((b,i)=>bytes[i]!==b))throw Error('Invalid PNG');
 const view=new DataView(bytes.buffer,bytes.byteOffset,bytes.byteLength);
 const kept:Uint8Array[]=[signature], compressed:Uint8Array[]=[];
 let pos=8,header=false,ended=false,idatEnded=false,channels=0;
 while(pos<bytes.length){
  if(pos+12>bytes.length)throw Error('Truncated PNG');
  const length=view.getUint32(pos),end=pos+12+length;
  if(length>MAX_ICON_BYTES||end>bytes.length)throw Error('Invalid PNG chunk');
  const type=String.fromCharCode(...bytes.subarray(pos+4,pos+8));
  if(!/^[A-Za-z]{4}$/.test(type)||crc32(bytes.subarray(pos+4,end-4))!==view.getUint32(end-4))throw Error('Invalid PNG checksum');
  if(!header&&type!=='IHDR')throw Error('PNG header required');
  if(type==='IHDR'){
   if(header||length!==13||view.getUint32(pos+8)!==128||view.getUint32(pos+12)!==128||bytes[pos+16]!==8||![2,6].includes(bytes[pos+17])||bytes[pos+18]!==0||bytes[pos+19]!==0||bytes[pos+20]!==0)throw Error('A 128 by 128 RGB/RGBA PNG is required');
   channels=bytes[pos+17]===6?4:3;header=true;kept.push(bytes.subarray(pos,end));
  } else if(type==='IDAT'){
   if(idatEnded)throw Error('Non-contiguous PNG data');
   compressed.push(bytes.subarray(pos+8,end-4));
  } else if(type==='IEND'){
   if(length!==0||compressed.length===0||end!==bytes.length)throw Error('Invalid PNG ending');
   ended=true;
  } else {
   if(compressed.length)idatEnded=true;
   if(type[0]===type[0].toUpperCase())throw Error('Unsupported critical PNG chunk');
   // EXIF, text, profiles, animation and all other ancillary chunks are discarded.
  }
  pos=end;
 }
 if(!ended)throw Error('Incomplete PNG');
 const packed=new Uint8Array(compressed.reduce((n,c)=>n+c.length,0));let offset=0;
 for(const c of compressed){packed.set(c,offset);offset+=c.length;}
 const expected=128*(128*channels+1),reader=new Blob([packed]).stream().pipeThrough(new DecompressionStream('deflate')).getReader();
 let decoded=0;const pixels=new Uint8Array(expected);
 try {
  while(true){const part=await reader.read();if(part.done)break;
   if(decoded+part.value.length>expected)throw Error('Oversized PNG pixels');
   for(let i=0;i<part.value.length;i++)if((decoded+i)%(128*channels+1)===0&&part.value[i]>4)throw Error('Invalid PNG filter');
   pixels.set(part.value,decoded);decoded+=part.value.length;
  }
 } finally {await reader.cancel().catch(()=>{});}
 if(decoded!==expected)throw Error('Incomplete PNG pixels');
 // Recompress only the bounded scanlines; discard even trailing data hidden in IDAT.
 const clean=new Uint8Array(await new Response(new Blob([pixels]).stream().pipeThrough(new CompressionStream('deflate'))).arrayBuffer());
 kept.push(chunk('IDAT',clean),chunk('IEND',new Uint8Array()));
 const output=new Uint8Array(kept.reduce((n,c)=>n+c.length,0));offset=0;
 for(const c of kept){output.set(c,offset);offset+=c.length;}
 return output;
}
