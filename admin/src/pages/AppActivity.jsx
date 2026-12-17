import { useEffect, useMemo, useState } from 'react';
import { MessagesSquare, CalendarDays, Layers, MapPinned, RefreshCw } from 'lucide-react';
import { useResource, filterRows } from '../data/useResource.js';
import { Banner, Button, DataTable, PageHeader, SearchInput, Spinner, StatCard, StatusPill } from '../components/ui.jsx';
import { formatRelative, titleCase } from '../lib/format.js';
import { hasMapCoordinates, osmEmbedUrl } from '../lib/maps.js';

const VIEWS = {
  enquiries: { title:'Property enquiries', subtitle:'Conversation metadata from the app inbox. Message contents stay out of this view.', icon:MessagesSquare,
    fields:['name','property_id'], columns:[{key:'name',header:'Conversation'},{key:'property_id',header:'Listing ID'}, {key:'last_message_at',header:'Latest activity',render:r=>formatRelative(r.last_message_at)}]},
  activity: { title:'Leads & workspace activity', subtitle:'Owner viewings, provider clients, reminders and invoice records.',icon:CalendarDays,
    fields:['title','workspace','kind'], columns:[{key:'title',header:'Record'},{key:'workspace',header:'Workspace',render:r=>titleCase(r.workspace)},{key:'kind',header:'Type',render:r=>titleCase(r.kind)},{key:'done',header:'Progress',render:r=><StatusPill status={r.done?'COMPLETED':'PENDING'}/>},{key:'created_at',header:'Created',render:r=>formatRelative(r.created_at)}]},
  plans: { title:'Plan interest', subtitle:'Expressions of interest from the app. These records do not activate subscriptions.',icon:Layers,
    fields:['plan','user_id'], columns:[{key:'plan',header:'Plan',render:r=>titleCase(r.plan)},{key:'user_id',header:'Account ID'},{key:'created_at',header:'Registered',render:r=>formatRelative(r.created_at)}]},
};

export function AppActivity({ resource,source }) {
  const config=VIEWS[resource], {rows,error,loading,reload}=useResource(resource);
  const [query,setQuery]=useState('');
  const visible=useMemo(()=>filterRows(rows,query,config.fields),[rows,query,config]);
  return <><PageHeader title={config.title} subtitle={config.subtitle} actions={<Button onClick={reload}><RefreshCw size={15}/> Refresh</Button>}/>
    {source==='demo'&&<Banner tone="warn">Demo workspace. No live records are loaded.</Banner>}
    {error&&<Banner tone="danger">{error} Verify the admin feature-access migration is deployed.</Banner>}
    <section className="stat-grid"><StatCard label="Loaded records" value={rows.length} icon={config.icon}/><StatCard label="Matching records" value={visible.length} hint="Search covers the loaded dataset" icon={config.icon}/></section>
    <section className="panel"><div className="panel-head"><h2>{config.title}</h2><SearchInput value={query} onChange={setQuery} placeholder="Search records"/></div>
      {loading?<Spinner label="Loading records…"/>:<DataTable rows={visible.map((row,index)=>({...row,id:row.id??`${row.user_id}-${row.plan}-${index}`}))} columns={config.columns.map(column=>({...column,render:column.render??(row=>String(row[column.key]??'—'))}))} empty="No records returned."/>}
    </section></>;
}

export function MapCoverage({source}) {
  const {rows,error,loading}=useResource('providers');
  const [selectedId,setSelectedId]=useState(null),[query,setQuery]=useState(''),[mapLoaded,setMapLoaded]=useState(false);
  const located=rows.filter(hasMapCoordinates), missing=rows.length-located.length;
  const selected=located.find(p=>p.id===selectedId)??located[0];
  useEffect(()=>setMapLoaded(false),[selected?.id]);
  const visible=filterRows(rows,query,['name','category']);
  return <><PageHeader title="Map coverage" subtitle="Provider location coverage for nearby service discovery."/>
    {source==='demo'&&<Banner tone="warn">Sample provider locations. The mobile preview has its own separate data.</Banner>}{error&&<Banner tone="danger">{error}</Banner>}
    <section className="stat-grid"><StatCard label="Mapped providers" value={located.length} icon={MapPinned} tone="info"/><StatCard label="Missing coordinates" value={missing} icon={MapPinned} tone={missing?'warn':'success'}/></section>
    <div className="map-coverage-grid"><section className="panel"><div className="panel-head"><h2>{selected?.name??'Provider map'}</h2><span className="muted">OpenStreetMap</span></div>
      {selected?<><div className="provider-map-frame">{!mapLoaded&&<div className="provider-map-loading" role="status">Loading street map…</div>}<iframe className="provider-map" title={`Map location for ${selected.name}`} src={osmEmbedUrl(selected)} onLoad={()=>setMapLoaded(true)} loading="lazy" referrerPolicy="strict-origin-when-cross-origin"/></div><a className="provider-map-link" href={`https://www.openstreetmap.org/?mlat=${selected.lat}&mlon=${selected.lng}#map=15/${selected.lat}/${selected.lng}`} target="_blank" rel="noopener noreferrer">Open location in OpenStreetMap ↗</a></>:<p>No provider coordinates are available.</p>}
      <p className="muted">Nearby eligibility still requires current qualification, availability and service coverage. A map pin alone does not establish eligibility.</p></section>
    <section className="panel"><div className="panel-head"><h2>Provider locations</h2><SearchInput value={query} onChange={setQuery} placeholder="Find a provider"/></div>
      {loading?<Spinner label="Loading coverage…"/>:<DataTable rows={visible} columns={[{key:'name',header:'Provider',render:r=>r.name},{key:'category',header:'Service',render:r=>r.category},{key:'map',header:'Location',render:r=>hasMapCoordinates(r)?<Button onClick={()=>setSelectedId(r.id)}>Show on map</Button>:<span className="muted">Not supplied</span>}]} empty="No providers returned."/>}
    </section></div></>;
}
