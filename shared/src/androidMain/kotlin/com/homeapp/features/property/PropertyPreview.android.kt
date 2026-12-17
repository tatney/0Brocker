package com.homeapp.features.property
import android.webkit.WebView
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
@Composable
internal actual fun PropertyPreviewDialog(onDismiss: () -> Unit) {
 Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
 Surface(Modifier.fillMaxSize()) { Column {
 TextButton(onClick = onDismiss) { Text("? Back to property") }
 AndroidView(modifier = Modifier.weight(1f).fillMaxWidth(), factory = { context -> WebView(context).apply {
 settings.javaScriptEnabled = true
 settings.allowFileAccess = false
 settings.allowContentAccess = false
 loadDataWithBaseURL("https://preview.homeapp.invalid/", propertyPreviewHtml, "text/html", "UTF-8", null)
 } }, onRelease = { it.stopLoading(); it.loadUrl("about:blank"); it.destroy() })
 } }
 }
}
private val propertyPreviewHtml = """﻿<!doctype html>
<html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover"><title>Interior tour</title>
<style>
*{box-sizing:border-box}body{margin:0;overflow:hidden;background:#e9e5dd;color:#173b35;font:14px system-ui}#scene{position:fixed;inset:0}canvas{display:block;touch-action:none}.panel{background:rgba(255,255,255,.94);box-shadow:0 4px 24px #18362b18;border-radius:18px}header{position:fixed;top:max(12px,env(safe-area-inset-top));left:12px;right:12px;display:flex;align-items:center;gap:12px;padding:8px 12px}h1{font-size:17px;margin:0}small{font-size:11px;color:#586862}button{font:inherit;min-height:44px;padding:10px 14px;border:1px solid #d3ded8;border-radius:12px;background:white;color:#173b35;cursor:pointer}button:focus-visible{outline:3px solid #d33b4e}button[aria-pressed=true]{background:#176e60;color:white;border-color:#176e60}#bottom{position:fixed;left:12px;right:12px;bottom:max(12px,env(safe-area-inset-bottom));padding:12px}nav{display:flex;gap:8px;overflow:auto;padding-bottom:8px}nav button{white-space:nowrap;flex-shrink:0}#info{display:flex;justify-content:space-between;align-items:center;gap:8px}#room{font-size:16px;margin:0 0 3px}#status{font-size:12px;color:#586862;margin:6px 0 0}#help{font-size:12px;color:#586862}#actions{display:flex;gap:6px;margin-top:10px}#actions button{flex:1}#hint{position:fixed;top:100px;left:50%;transform:translateX(-50%);white-space:nowrap;padding:8px 12px;font-size:12px;pointer-events:none}
</style>
<div id="scene" role="img" aria-label="Interactive furnished sample home interior"></div>
<header class="panel"><button id="back" hidden style="display:none" aria-label="Back to property">← Back</button><div><h1>Inside the home</h1><small>Illustrative sample · not this listing’s actual interior</small></div></header>
<div id="hint" class="panel">Drag to look around · pinch to zoom</div>
<section id="bottom" class="panel" aria-label="Tour navigation"><nav aria-label="Choose room"><button data-room="overview" aria-pressed="true">Whole home</button><button data-room="living" aria-pressed="false">Living room</button><button data-room="kitchen" aria-pressed="false">Kitchen</button><button data-room="bedroom" aria-pressed="false">Bedroom</button><button data-room="wardrobe" aria-pressed="false">Wardrobe</button><button data-room="bathroom" aria-pressed="false">Bathroom</button></nav><div id="info"><div><h2 id="room">Whole home</h2><span id="help">Roof-free layout with furnished rooms</span></div><button id="next">Next room →</button></div><div id="actions"><button id="reset">Reset view</button><button id="rotate" aria-pressed="false">Start rotation</button></div><p id="status" role="status">Loading interior tour…</p></section>
<script type="importmap">{"imports":{"three":"https://cdn.jsdelivr.net/npm/three@0.180.0/build/three.module.js","three/addons/":"https://cdn.jsdelivr.net/npm/three@0.180.0/examples/jsm/"}}</script>
<script type="module">
const status=document.querySelector('#status');document.querySelector('#back').onclick=()=>{if(location.hash==='#tour'){history.back();}else if(history.length>1){history.back();}else{location.href='./';}};
const timeout=setTimeout(()=>status.textContent='Still loading. Check your connection and reopen the tour.',15000);
try{
const THREE=await import('three'),{OrbitControls}=await import('three/addons/controls/OrbitControls.js');
const host=document.querySelector('#scene'),scene=new THREE.Scene();scene.background=new THREE.Color('#e9e5dd');
const camera=new THREE.PerspectiveCamera(58,1,.05,100),renderer=new THREE.WebGLRenderer({antialias:true});renderer.setPixelRatio(Math.min(devicePixelRatio,2));renderer.outputColorSpace=THREE.SRGBColorSpace;host.append(renderer.domElement);
const controls=new OrbitControls(camera,renderer.domElement);controls.maxPolarAngle=Math.PI*.49;controls.enablePan=false;
scene.add(new THREE.HemisphereLight(0xffffff,0x9c8e78,2.8));const sun=new THREE.DirectionalLight(0xfff4df,3);sun.position.set(2,12,6);scene.add(sun);
const materials=new Map();function material(color){if(!materials.has(color))materials.set(color,new THREE.MeshStandardMaterial({color,roughness:.75}));return materials.get(color);}
function box(w,h,d,x,y,z,color){const mesh=new THREE.Mesh(new THREE.BoxGeometry(w,h,d),material(color));mesh.position.set(x,y,z);scene.add(mesh);return mesh;}
function cylinder(r,h,x,y,z,color){const mesh=new THREE.Mesh(new THREE.CylinderGeometry(r,r,h,24),material(color));mesh.position.set(x,y,z);scene.add(mesh);return mesh;}
// 10 x 8 metre illustrative layout, open ceilings for unobstructed inspection.
box(10.4,.18,8.4,0,-.15,0,'#c5baa8');box(5,.08,4,-2.5,0,2,'#c5a27d');box(5,.08,4,2.5,0,2,'#d5b58e');box(5,.08,4,-2.5,0,-2,'#d9c7ae');box(5,.08,4,2.5,0,-2,'#c4d6d0');
const walls=[];function wall(w,d,x,z){walls.push(box(w,2.8,d,x,1.4,z,'#faf1e4'));}
wall(10,.12,0,-4);wall(.12,8,-5,0);wall(.12,8,5,0);wall(10,.12,0,4);
// Doorway openings between rooms.
wall(3.5,.12,-3.25,0);wall(3.5,.12,3.25,0);wall(.12,2.7,0,-2.65);wall(.12,2.7,0,2.65);
// Living room: sofa, armchair, rug, coffee table, television and shelving.
box(3,.03,2.5,-2.7,.08,2,'#e7dfce');box(2.8,.45,.9,-2.8,.45,3.2,'#548d80');box(2.8,.65,.18,-2.8,.8,3.65,'#548d80');for(const x of [-4.1,-1.5])box(.2,.6,1,x,.65,3.2,'#32695e');for(const x of [-3.6,-2.8,-2])box(.65,.12,.65,x,.72,3.15,'#b4c9ba');box(1.2,.4,.65,-2.8,.3,1.75,'#9d714e');box(.7,.6,.7,-4.2,.45,1.5,'#c78b63');box(2,.4,.45,-2.6,.3,.4,'#9d714e');box(1.6,.95,.08,-2.6,1.15,.24,'#243a3b');
// Kitchen: lower units, countertop, sink, hob, oven, fridge and dining table.
box(3.3,.9,.65,-2.8,.5,-3.5,'#45786c');box(3.4,.09,.72,-2.8,1,-3.5,'#f7f1e7');box(.9,.04,.5,-2.6,1.06,-3.5,'#6b8587');cylinder(.035,.35,-2.6,1.23,-3.7,'#aab8b5');box(.7,.04,.5,-3.8,1.06,-3.5,'#263c3d');for(const x of [-4,-3.65])for(const z of [-3.65,-3.35])cylinder(.1,.02,x,1.09,z,'#748c85');box(.8,.9,.7,-3.8,.5,-3.5,'#314b4b');box(.6,.45,.03,-3.8,.5,-3.13,'#172b2d');box(.85,2,.8,-.65,1.05,-3.45,'#bcc9c4');box(.88,.03,.82,-.65,1.45,-3.45,'#70887e');box(1.5,.12,1,-2.7,.85,-1.5,'#c99765');for(const x of [-3.3,-2.1])for(const z of [-2,-1]){box(.4,.5,.4,x,.3,z,'#668f7b');box(.4,.5,.08,x,.75,z,'#668f7b');}for(const x of [-4,-3,-2])box(.8,.7,.35,x,2,-3.8,'#e6d5bb');
// Bedroom and wardrobe: bed, quilt, pillows, bedside tables, full-height storage.
box(1.9,.35,2.3,2.5,.3,2,'#a57a55');box(1.85,.25,2.2,2.5,.6,2,'#f6eddf');box(1.85,.1,1.45,2.5,.78,1.6,'#c1846b');box(2,.95,.15,2.5,.65,3.2,'#a57a55');for(const x of [2.05,2.95])box(.65,.15,.45,x,.82,2.7,'#faf7ec');for(const x of [1,4]){box(.55,.6,.5,x,.35,2.8,'#bc9369');cylinder(.15,.22,x,.8,2.8,'#f5dfb2');}
box(1.8,2.45,.65,3.9,1.25,.55,'#987553');for(const x of [3.35,3.9,4.45]){box(.5,2.3,.05,x,1.25,.91,'#d0b18b');box(.035,.25,.04,x+.15,1.3,.95,'#624c36');}box(.7,1.8,.05,1,.95,.2,'#a8c4bd');
// Bathroom: shower enclosure, vanity, basin, mirror and toilet.
box(1.5,.12,1.6,4,.12,-3,'#f3f3e9');const glass=new THREE.MeshStandardMaterial({color:'#a9d7d3',transparent:true,opacity:.22,roughness:.15,depthWrite:false});const shower=box(.04,2.2,1.6,3.2,1.2,-3,'#a9d7d3');shower.material=glass;cylinder(.035,1.8,4.7,1.2,-3.6,'#a5b8b5');box(.3,.05,.3,4.6,2.1,-3.6,'#acbeba');box(1.4,.8,.6,1.3,.5,-3.5,'#618e84');box(1.5,.1,.65,1.3,.95,-3.5,'#fcfaf2');cylinder(.3,.12,1.3,1.05,-3.5,'#ffffff');box(1.1,1,.06,1.3,1.85,-3.88,'#a8c5c0');cylinder(.3,.4,3.6,.3,-1.1,'#fcfaf4');box(.6,.65,.25,3.6,.65,-1.5,'#fcfaf4');
const presets={overview:{name:'Whole home',help:'Roof-free furnished layout',eye:[12,14,15],target:[0,0,0]},living:{name:'Living room',help:'Sofa, lounge seating and entertainment area',eye:[-1.1,1.65,.65],target:[-2.8,1,2.8]},kitchen:{name:'Kitchen',help:'Cooking area, storage and dining space',eye:[-1,1.65,-.6],target:[-3,1,-3.3]},bedroom:{name:'Bedroom',help:'Bed, bedside lighting and storage',eye:[.65,1.65,.65],target:[2.5,.9,2.4]},wardrobe:{name:'Wardrobe',help:'Full-height bedroom storage',eye:[1.6,1.65,1.9],target:[3.9,1.3,.6]},bathroom:{name:'Bathroom',help:'Shower, vanity, mirror and toilet',eye:[.7,1.65,-.6],target:[3.4,1,-2.8]}};
let current='overview',rotating=false;const reduced=matchMedia('(prefers-reduced-motion: reduce)'),rotate=document.querySelector('#rotate');function render(){controls.update();renderer.render(scene,camera);}controls.addEventListener('change',()=>renderer.render(scene,camera));
function stop(){rotating=false;controls.autoRotate=false;renderer.setAnimationLoop(null);rotate.textContent='Start rotation';rotate.setAttribute('aria-pressed','false');}
function showRoom(key){stop();current=key;const p=presets[key];walls.forEach(w=>w.visible=key!=='overview');controls.minDistance=key==='overview'?8:.3;controls.maxDistance=key==='overview'?35:4.5;camera.position.fromArray(p.eye);controls.target.fromArray(p.target);document.querySelectorAll('[data-room]').forEach(b=>b.setAttribute('aria-pressed',String(b.dataset.room===key)));document.querySelector('#room').textContent=p.name;document.querySelector('#help').textContent=p.help;render();}
document.querySelectorAll('[data-room]').forEach(b=>b.onclick=()=>showRoom(b.dataset.room));document.querySelector('#next').onclick=()=>{const keys=Object.keys(presets);showRoom(keys[(keys.indexOf(current)+1)%keys.length]);};document.querySelector('#reset').onclick=()=>showRoom(current);
rotate.onclick=()=>{if(rotating){stop();return;}if(reduced.matches){status.textContent='Reduced motion enabled. Drag to explore manually.';return;}rotating=true;controls.autoRotate=true;rotate.textContent='Pause rotation';rotate.setAttribute('aria-pressed','true');renderer.setAnimationLoop(render);};document.addEventListener('visibilitychange',()=>{if(document.hidden)stop();});reduced.addEventListener('change',()=>{if(reduced.matches)stop();});
const observer=new ResizeObserver(()=>{camera.aspect=host.clientWidth/host.clientHeight;camera.updateProjectionMatrix();renderer.setSize(host.clientWidth,host.clientHeight);render();});observer.observe(host);renderer.domElement.addEventListener('webglcontextlost',e=>{e.preventDefault();stop();status.textContent='Rendering interrupted. Close and reopen the tour.';});window.addEventListener('pagehide',()=>{stop();observer.disconnect();controls.dispose();scene.traverse(o=>o.geometry?.dispose());materials.forEach(m=>m.dispose());glass.dispose();renderer.dispose();},{once:true});
showRoom('living');clearTimeout(timeout);status.textContent='Demo interior · room layouts and furnishings are illustrative.';
}catch(e){clearTimeout(timeout);status.textContent='Interior tour unavailable. Check your connection and WebGL support, then reopen.';}
</script></html>
"""
