export async function prepareServiceIcon(file) {
  if(!file||!['image/png','image/webp'].includes(file.type)||file.size<1||file.size>2*1024*1024)
    throw new Error('Choose a PNG or WebP image up to 2 MB.');
  const bytes=new Uint8Array(await file.arrayBuffer());
  const png=[137,80,78,71,13,10,26,10].every((b,i)=>bytes[i]===b);
  const webp=String.fromCharCode(...bytes.slice(0,4))==='RIFF'&&String.fromCharCode(...bytes.slice(8,12))==='WEBP';
  if(!png&&!webp)throw new Error('The selected file is not a PNG or WebP image.');
  let bitmap;
  try {
    bitmap=await createImageBitmap(file);
    if(bitmap.width>4096||bitmap.height>4096)throw new Error('Choose an image no larger than 4096 by 4096 pixels.');
    const canvas=document.createElement('canvas');canvas.width=128;canvas.height=128;
    const ctx=canvas.getContext('2d');if(!ctx)throw new Error('Image previews are unavailable in this browser.');
    const scale=Math.min(128/bitmap.width,128/bitmap.height),width=bitmap.width*scale,height=bitmap.height*scale;
    ctx.drawImage(bitmap,(128-width)/2,(128-height)/2,width,height);
    const blob=await new Promise(resolve=>canvas.toBlob(resolve,'image/png'));
    if(!blob||blob.size>131072)throw new Error('Unable to prepare this icon.');
    const normalized=new Uint8Array(await blob.arrayBuffer());
    const base64=btoa(Array.from(normalized,b=>String.fromCharCode(b)).join(''));
    return {base64,dataUrl:'data:image/png;base64,'+base64};
  } catch(error) {throw new Error(error.message?.startsWith('Choose')?error.message:'Unable to read this image. Choose another PNG or WebP.');}
  finally {bitmap?.close();}
}
