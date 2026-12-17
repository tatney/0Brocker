@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
package com.homeapp.features.property
import kotlinx.serialization.json.*
@JsFun("""(kind,done)=>{const input=document.createElement('input');input.type='file';input.accept=kind==='model'?'.glb,model/gltf-binary':'.jpg,.jpeg,.png,image/jpeg,image/png';let finished=false;const finish=v=>{if(!finished){finished=true;done(v);input.remove();}};input.oncancel=()=>finish('');input.onchange=()=>{const file=input.files[0];if(!file){finish('');return;}if(file.size>(kind==='model'?30:10)*1024*1024){finish('!File exceeds the upload size limit');return;}const reader=new FileReader();reader.onerror=()=>finish('!Cannot read this file');reader.onload=()=>finish(JSON.stringify({name:file.name,data:String(reader.result).split(',')[1]}));reader.readAsDataURL(file);};input.style.display='none';document.body.append(input);input.click();}""")
private external fun browserPick(kind: String, done: (String) -> Unit)
actual fun pickTourFile(kind: String, done: (TourFile?, String?) -> Unit) { browserPick(kind) { result -> if (result.isEmpty()) { done(null,null); return@browserPick }
 if (result.startsWith("!")) { done(null,result.drop(1)); return@browserPick }
 try { val value=kotlinx.serialization.json.Json.parseToJsonElement(result).jsonObject;done(TourFile(value.getValue("name").jsonPrimitive.content,kotlin.io.encoding.Base64.decode(value.getValue("data").jsonPrimitive.content)),null) }
 catch (_: Exception) { done(null,"Could not read the selected file") } } }
