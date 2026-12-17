import {useEffect,useRef,useState} from 'react';
import {coordinate,world,importBoundary} from '../lib/launch-map.js';
import {Button} from './ui.jsx';
const W=800,H=420;
export function BoundaryEditor({value,onChange,readOnly=false}) {
 const [centre,setCentre]=useState(value[0]??[32.29,1.37]),[zoom,setZoom]=useState(value.length?14:7);
 const [mode,setMode]=useState('pan'),[paste,setPaste]=useState(''),[error,setError]=useState('');
 const [position,setPosition]=useState(centre.join(', '));
 const [tileError,setTileError]=useState(false);
 useEffect(()=>setTileError(false),[centre,zoom]);
 const drag=useRef(null),svg=useRef(null);
 const origin=world(centre,zoom),left=origin[0]-W/2,top=origin[1]-H/2;
 const project=p=>{const xy=world(p,zoom);return [xy[0]-left,xy[1]-top];};
 const screen=e=>{const box=svg.current.getBoundingClientRect();return [(e.clientX-box.left)*W/box.width,(e.clientY-box.top)*H/box.height];};
 const tiles=[];for(let x=Math.floor(left/256);x<=Math.floor((left+W)/256);x++)for(let y=Math.floor(top/256);y<=Math.floor((top+H)/256);y++)if(x>=0&&y>=0&&x<2**zoom&&y<2**zoom)tiles.push({x,y});
 const move=(dx,dy)=>setCentre(coordinate([origin[0]+dx,origin[1]+dy],zoom));
 return <div className="boundary-editor">
  <div className="launch-toolbar">
   {!readOnly&&<Button onClick={()=>setMode(mode==='draw'?'pan':'draw')}>{mode==='draw'?'Drawing · switch to move':'Move map · switch to draw'}</Button>}
   <Button onClick={()=>setZoom(Math.min(19,zoom+1))}>Zoom in</Button><Button onClick={()=>setZoom(Math.max(5,zoom-1))}>Zoom out</Button>
   <Button onClick={()=>move(-180,0)}>West</Button><Button onClick={()=>move(180,0)}>East</Button><Button onClick={()=>move(0,-120)}>North</Button><Button onClick={()=>move(0,120)}>South</Button>
  </div>
  <svg ref={svg} viewBox={`0 0 ${W} ${H}`} className="boundary-map" role="img" aria-label="Coverage boundary map. Draw points by clicking, or use coordinate import below."
   onPointerDown={e=>{if(e.button!==0)return;drag.current={start:screen(e),origin,vertex:e.target.dataset.vertex};e.currentTarget.setPointerCapture(e.pointerId);}}
   onPointerUp={e=>{const d=drag.current;drag.current=null;if(!d)return;const end=screen(e),dx=end[0]-d.start[0],dy=end[1]-d.start[1];
    if(d.vertex!==undefined&&!readOnly){const p=coordinate([left+end[0],top+end[1]],zoom);onChange(value.map((v,i)=>i===Number(d.vertex)?p:v));}
    else if(mode==='draw'&&!readOnly&&Math.hypot(dx,dy)<8&&value.length<200)onChange([...value,coordinate([left+end[0],top+end[1]],zoom)]);
    else setCentre(coordinate([d.origin[0]-dx,d.origin[1]-dy],zoom));
   }}>
   <rect width={W} height={H} fill="#e6eae4"/>
   {tiles.map(t=><image key={`${zoom}/${t.x}/${t.y}`} href={`https://tile.openstreetmap.org/${zoom}/${t.x}/${t.y}.png`} x={t.x*256-left} y={t.y*256-top} width="256" height="256" onError={()=>setTileError(true)}/>)}
   <polygon points={value.map(p=>project(p).join(',')).join(' ')} fill="#0f766e33" stroke="#0f766e" strokeWidth="3" pointerEvents="none"/>
   {value.map((p,i)=>{const [x,y]=project(p);return <g key={i}><circle data-vertex={i} cx={x} cy={y} r="8" fill="#fff" stroke="#0f766e" strokeWidth="3"/><text x={x+11} y={y-8} fontSize="13" pointerEvents="none">{i+1}</text></g>;})}
  </svg>
  {tileError&&<p role="status">Some map tiles could not load. Check your connection before drawing against streets, or import a verified boundary.</p>}
  <div className="launch-map-credit"><span>{value.length} boundary points · drag a point to adjust it</span><a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noreferrer">© OpenStreetMap contributors</a></div>
  {!readOnly&&<><div className="launch-toolbar"><Button disabled={!value.length} onClick={()=>onChange(value.slice(0,-1))}>Undo point</Button><Button disabled={!value.length} onClick={()=>onChange([])}>Clear outline</Button></div>
   <label>Move map to longitude, latitude<input value={position} onChange={e=>setPosition(e.target.value)}/></label>
   <Button onClick={()=>{const p=position.split(',').map(Number);if(p.length===2&&p.every(Number.isFinite)&&Math.abs(p[0])<=180&&Math.abs(p[1])<=85){setCentre(p);setZoom(14);setError('');}else setError('Enter valid longitude, latitude.');}}>Go to coordinates</Button>
   <details><summary>Import or edit boundary coordinates</summary><p>Paste a GeoJSON Polygon without holes, or a list of [longitude, latitude] points. The server checks for crossed edges.</p>
    <textarea aria-label="Boundary coordinates" rows="5" value={paste} onChange={e=>setPaste(e.target.value)} placeholder="Paste boundary coordinates"/>
    <Button onClick={()=>{try{const p=importBoundary(paste);onChange(p);setCentre(p[0]);setZoom(14);setError('');}catch(e){setError(e.message);}}}>Apply coordinates</Button>
    <Button onClick={()=>setPaste(JSON.stringify(value))}>Load current coordinates</Button>
   </details></>}
  {error&&<p role="alert">{error}</p>}
 </div>;
}
