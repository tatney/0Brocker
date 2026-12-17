import {useState} from 'react';
import {useResource} from '../data/useResource.js';
import {supabase} from '../lib/supabase.js';
import {Banner,Button,DataTable,PageHeader} from '../components/ui.jsx';

export function PrivacyRequests(){
 const {rows,setRows,source,error,loading}=useResource('privacyRequests');
 const [selected,setSelected]=useState(null),[response,setResponse]=useState(''),[failure,setFailure]=useState(''),[busy,setBusy]=useState(false);
 async function review(status){
  setBusy(true);setFailure('');
  try{
   if(source==='demo')throw new Error('Privacy requests require the live backend; sample mode never changes a real request.');
   const {error}=await supabase.rpc('review_privacy_request',{p_id:selected.id,p_status:status,p_response:response.trim()});
   if(error)throw error;
   setRows(rows.map(r=>r.id===selected.id?{...r,status,response:response.trim()}:r));setSelected(null);
  }catch(e){setFailure(e.message);}finally{setBusy(false);}
 }
 return <>
  <PageHeader title="Privacy requests" subtitle="Review data-subject requests and calendar-month response deadlines."/>
  <Banner tone="warn">The controller identity, privacy contact, retention policy and fulfilment process still need approval. Queue actions cannot mark an account erased or a request fulfilled. Arrange verified fulfilment and a response to the requester.</Banner>
  {(error||failure)&&<Banner tone="danger">{error||failure}</Banner>}
  {loading?<p>Loading requests…</p>:<DataTable rows={rows} empty="No privacy requests." columns={[
   {key:'kind',header:'Request',render:r=>r.kind},
   {key:'status',header:'Status',render:r=>r.status},
   {key:'due_at',header:'Response due',render:r=><span className={Date.parse(r.due_at)<Date.now()&&!['COMPLETED','REJECTED'].includes(r.status)?'action-error':''}>{r.due_at?.slice(0,10)}</span>},
   {key:'detail',header:'Details',render:r=>r.detail||'No extra details'},
   {key:'review',header:'Review',render:r=><Button onClick={()=>{setSelected(r);setResponse('');}}>Review request</Button>},
  ]}/>}
  {selected&&<section className="panel" style={{padding:20,marginTop:16}}>
   <h2>{selected.kind} request</h2>
   <p>Reference: {selected.id}</p><p>{selected.detail}</p>
   <label htmlFor="privacy-response">Response visible to requester</label>
   <textarea id="privacy-response" rows={4} maxLength={3000} value={response} onChange={e=>setResponse(e.target.value)} style={{width:'100%'}}/>
   <Button disabled={busy||response.trim().length<5} onClick={()=>review('IN_REVIEW')}>Start review</Button>
   <Button disabled={busy||response.trim().length<5} onClick={()=>review('NEEDS_INFORMATION')}>Request information</Button>
   <Button onClick={()=>setSelected(null)}>Close</Button>
  </section>}
 </>;
}
