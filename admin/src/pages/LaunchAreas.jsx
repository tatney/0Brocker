import {useEffect,useState} from 'react';
import '../launch-areas.css';
import {supabase} from '../lib/supabase.js';
import {Banner,Button,PageHeader,Spinner} from '../components/ui.jsx';
import {BoundaryEditor} from '../components/BoundaryEditor.jsx';
import {CAPABILITIES,label} from '../lib/launch-map.js';
const emptyArea=()=>({id:null,name:'',status:'DRAFT',boundary:[],capabilities:{},revision:null});
export function LaunchAreas({source}) {
 const [data,setData]=useState(null),[area,setArea]=useState(emptyArea),[scene,setScene]=useState(null),[error,setError]=useState(''),[notice,setNotice]=useState(''),[busy,setBusy]=useState(false);
 const [tester,setTester]=useState({area:'',user:'',days:7}),[link,setLink]=useState({});
 const rpc=async(name,args={})=>{if(source!=='live')throw Error('Connect an administrator account to save launch settings.');const {data,error}=await supabase.rpc(name,args);if(error)throw error;return data;};
 const reload=async()=>{setError('');try{setData(source==='live'?await rpc('admin_launch_overview'):{settings:{enabled:false,scenes_enabled:false},areas:[],interests:[],scenes:[],testers:[]});}catch(e){setError(e.message);}};
 useEffect(()=>{reload();},[source]);
 const act=async(action,message)=>{setBusy(true);setError('');setNotice('');try{await action();await reload();setNotice(message);}catch(e){setError(e.message);}finally{setBusy(false);}};
 const settings=data?.settings;
 return <><PageHeader title="Launch areas" subtitle="Decide where Hive operates. Service coverage and 3D capture have separate boundaries."/>
  {source!=='live'&&<Banner tone="warn">Preview only. No area is selected or saved and no customers are notified.</Banner>}
  {error&&<Banner tone="danger">{error}</Banner>}{notice&&<Banner>{notice}</Banner>}
  {!data&&!error&&<Spinner label="Loading launch controls…"/>}
  {data&&<>
   <section className="panel launch-panel"><h2>Release controls</h2><p>No launch area is assumed. Prepare areas before turning on coverage enforcement. Existing bookings remain available.</p>
    <div className="launch-toolbar"><Button disabled={busy||source!=='live'} onClick={()=>act(()=>rpc('admin_launch_settings',{p_enabled:!settings.enabled,p_scenes_enabled:settings.scenes_enabled}),'Coverage control updated.')}>{settings.enabled?'Disable area restrictions':'Enable coverage enforcement'}</Button>
    <Button disabled={busy||source!=='live'} onClick={()=>act(()=>rpc('admin_launch_settings',{p_enabled:settings.enabled,p_scenes_enabled:!settings.scenes_enabled}),'3D access control updated.')}>{settings.scenes_enabled?'Disable all 3D access':'Enable authorised 3D access'}</Button></div>
    <p>Coverage enforcement: <strong>{settings.enabled?'On':'Off — existing discovery continues'}</strong>. 3D access: <strong>{settings.scenes_enabled?'Controlled by each release':'Off for everyone'}</strong>.</p>
   </section>
   <div className="launch-grid"><section className="panel launch-panel"><h2>Areas</h2><Button onClick={()=>{setArea(emptyArea());setScene(null);}}>New area</Button>
    {!data.areas.length&&<p>No launch areas yet. Name an area and draw its outline to begin.</p>}
    {data.areas.map(a=><button className="launch-area-row" key={a.id} onClick={()=>{setArea(a);setScene(null);}}><strong>{a.name}</strong><span>{label(a.status)} · {Object.keys(a.capabilities).length} services</span></button>)}
   </section><section className="panel launch-panel"><h2>{area.id?'Edit area':'Prepare a new area'}</h2>
    <form onSubmit={e=>{e.preventDefault();act(async()=>{const id=await rpc('admin_save_launch_area',{p_id:area.id,p_name:area.name,p_status:area.status,p_boundary:area.boundary,p_capabilities:area.capabilities,p_revision:area.revision});const next=await rpc('admin_launch_overview');setArea(next.areas.find(a=>a.id===id));},'Area saved. Eligible subscribers receive one in-app notification when their service goes live.');}}>
     <label>Area name<input required minLength={2} maxLength={100} value={area.name} onChange={e=>setArea({...area,name:e.target.value})}/></label>
     <label>Area stage<select value={area.status} onChange={e=>setArea({...area,status:e.target.value})}>{['DRAFT','PREPARING','PILOT','LIVE','PAUSED'].map(s=><option key={s}>{s}</option>)}</select></label>
     <p>Drafts are private. Preparing areas can collect interest. Pilot availability is labelled. A paused area accepts no new bookings.</p>
     <BoundaryEditor key={area.id??'new'} value={area.boundary} onChange={boundary=>setArea({...area,boundary})}/>
     <h3>Availability by service</h3><div className="launch-capabilities">{CAPABILITIES.map(c=><label key={c}>{label(c)}<select value={area.capabilities[c]??''} onChange={e=>{const capabilities={...area.capabilities};if(e.target.value)capabilities[c]=e.target.value;else delete capabilities[c];setArea({...area,capabilities});}}><option value="">Not offered</option>{['PREPARING','PILOT','LIVE','PAUSED'].map(s=><option key={s}>{s}</option>)}</select></label>)}</div>
     <Button type="submit" variant="primary" disabled={busy||source!=='live'||area.boundary.length<3}>Save area</Button>
    </form>
   </section></div>
   <section className="panel launch-panel"><h2>Area requests</h2><p>Counts include opted-in accounts only. Requests outside known areas can be linked when an area is prepared. Alerts appear in Hive notifications; email and push delivery are not enabled here.</p>
    {!data.interests.length&&<p>No area requests yet.</p>}
    {data.interests.map((i,n)=><div className="launch-interest" key={n}><strong>{i.label}</strong><span>{label(i.capability)} · {i.subscribers} interested</span>{!i.area_id&&<><select aria-label={`Link ${i.label} to an area`} value={link[i.label]??''} onChange={e=>setLink({...link,[i.label]:e.target.value})}><option value="">Choose matching area</option>{data.areas.filter(a=>a.status!=='DRAFT').map(a=><option key={a.id} value={a.id}>{a.name}</option>)}</select><Button disabled={!link[i.label]||busy} onClick={()=>act(()=>rpc('admin_link_launch_interest',{p_label:i.label,p_area:link[i.label]}),'Request linked to area.')}>Link area</Button></>}</div>)}
   </section>
   <section className="panel launch-panel"><h2>Private 3D releases</h2><p>Prepare access and capture boundaries here. A scene needs actual captured assets and a compatible viewer. No sample city is published to customers.</p>
    <Button disabled={!area.id} onClick={()=>setScene({id:null,area_id:area.id,name:'',boundary:[],stage:'INTERNAL',reviewed:false})}>New capture for selected area</Button>
    {data.scenes.map(s=><button className="launch-area-row" key={s.id} onClick={()=>setScene(s)}><strong>{s.name}</strong><span>{s.stage}</span></button>)}
    {scene&&<form onSubmit={e=>{e.preventDefault();act(async()=>{const id=await rpc('admin_save_launch_scene',{p_id:scene.id,p_area:scene.area_id,p_name:scene.name,p_boundary:scene.boundary,p_stage:scene.stage,p_reviewed:scene.reviewed});setScene({...scene,id});},'3D release saved. Access remains subject to the global control.');}}>
     <label>Capture name<input required minLength={2} value={scene.name} onChange={e=>setScene({...scene,name:e.target.value})}/></label>
     <BoundaryEditor key={scene.id??'new-scene'} value={scene.boundary} onChange={boundary=>setScene({...scene,boundary})}/>
     <label>Release stage<select value={scene.stage} onChange={e=>setScene({...scene,stage:e.target.value})}>{['INTERNAL','PILOT','PUBLIC'].map(s=><option key={s}>{s}</option>)}</select></label>
     <label className="launch-checkbox"><input type="checkbox" checked={scene.reviewed} onChange={e=>setScene({...scene,reviewed:e.target.checked})}/>Capture accuracy, building links and phone performance reviewed</label>
     {scene.id&&<p>Private storage folder: <code>neighbourhood-scenes/{scene.id}/</code>. The entry file must be tileset.json. Upload assets during internal testing.</p>}
     <Button type="submit" disabled={busy||scene.boundary.length<3}>Save 3D release</Button>
    </form>}
    <h3>Test access</h3><p>Grant an existing account access to internal and pilot scenes in an area for up to 90 days.</p>
    <form className="launch-toolbar" onSubmit={e=>{e.preventDefault();act(()=>rpc('admin_launch_tester',{p_area:tester.area,p_user:tester.user,p_expires:new Date(Date.now()+Number(tester.days)*86400000).toISOString()}),'Tester access saved.');}}>
     <label>Area<select required value={tester.area} onChange={e=>setTester({...tester,area:e.target.value})}><option value="">Choose area</option>{data.areas.map(a=><option key={a.id} value={a.id}>{a.name}</option>)}</select></label>
     <label>Account UUID<input required value={tester.user} onChange={e=>setTester({...tester,user:e.target.value})}/></label>
     <label>Days<input required type="number" min="1" max="90" value={tester.days} onChange={e=>setTester({...tester,days:e.target.value})}/></label><Button type="submit" disabled={busy}>Grant access</Button>
    </form>
    {data.testers.map(t=><div className="launch-interest" key={t.area_id+t.user_id}><span>{t.user_id} · expires {new Date(t.expires_at).toLocaleDateString()}</span><Button disabled={busy} onClick={()=>act(()=>rpc('admin_launch_tester',{p_area:t.area_id,p_user:t.user_id,p_expires:null}),'Tester access removed.')}>Remove access</Button></div>)}
   </section>
  </>}
 </>;
}
