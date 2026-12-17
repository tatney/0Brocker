import { useEffect, useRef, useState } from 'react';
import { supabase, isSupabaseConfigured } from '../lib/supabase.js';
import { isTestWorkspace } from '../lib/workspace.js';
import { Banner, Button, DataTable, PageHeader } from '../components/ui.jsx';
import { ServiceIcon, serviceIcons, resolveServiceIcon } from '../components/ServiceIcon.jsx';
import {prepareServiceIcon} from '../lib/serviceIconUpload.js';

const categories = ['CLEANING','PLUMBING','ELECTRICAL','PAINTING','REPAIRS','MOVING','CARPENTRY','AC_REPAIR','PEST_CONTROL','GARDENING','INTERIOR_DESIGN','BEAUTY','AUTOMOTIVE','APPLIANCE','CHEF','WELDING'];
const empty = { name: '', category: 'PLUMBING', keywords: '', icon_key: '', icon_asset_id: null, active: true };
export function Services() {
  const demo = !isSupabaseConfigured || isTestWorkspace();
  const [rows, setRows] = useState([]), [form, setForm] = useState(empty);
  const [error, setError] = useState(''), [busy, setBusy] = useState(false), [loading, setLoading] = useState(true);
  const [icons,setIcons]=useState([]),[iconName,setIconName]=useState(''),[prepared,setPrepared]=useState(null);
  const [preparing,setPreparing]=useState(false),[uploading,setUploading]=useState(false),[notice,setNotice]=useState('');
  const fileInput=useRef(null);
  useEffect(() => { let alive = true;
    async function load() {
      try {
        const result = demo ? { data: JSON.parse(localStorage.getItem('service-definitions-demo') || '[]') } : await supabase.from('service_definitions').select('*').order('name');
        if (result.error) throw result.error;
        if (alive) setRows(result.data);
        const library=demo ? {data:JSON.parse(localStorage.getItem('service-icons-demo') || '[]')} : await supabase.from('service_icon_assets').select('id,label').eq('published',true).order('created_at',{ascending:false});
        if(library.error)throw library.error;
        if(alive)setIcons(library.data);
      } catch (e) { if (alive) setError(e.message); }
      finally { if (alive) setLoading(false); }
    }
    load(); return () => { alive = false; };
  }, [demo]);
  async function selectImage(event) {
    const file=event.target.files?.[0];setPrepared(null);setError('');setNotice('');if(!file)return;
    setPreparing(true);
    try {setPrepared(await prepareServiceIcon(file));if(!iconName)setIconName(file.name.replace(/\.[^.]+$/,'').slice(0,60));}
    catch(e){setError(e.message);event.target.value='';}finally{setPreparing(false);}
  }
  async function uploadIcon() {
    setError('');setNotice('');setUploading(true);
    try {
      const label=iconName.trim();if(label.length<2||label.length>60||!prepared)throw new Error('Choose an image and enter an icon name of 2–60 characters.');
      let asset;
      if(demo){
        const existing=icons.find(i=>i.data_url===prepared.dataUrl);
        asset=existing || {id:crypto.randomUUID(),label,data_url:prepared.dataUrl};
      } else {
        const {data,error}=await supabase.functions.invoke('service-icon-upload',{body:{label,png:prepared.base64}});
        if(error){let message;try{message=(await error.context?.json())?.error;}catch{}throw new Error(message || 'Unable to upload the icon. Please try again.');}
        asset=data;
      }
      const updated=[asset,...icons.filter(i=>i.id!==asset.id)];
      if(demo)localStorage.setItem('service-icons-demo',JSON.stringify(updated));
      setIcons(updated);setForm(current=>({...current,icon_key:'',icon_asset_id:asset.id}));
      setPrepared(null);setIconName('');if(fileInput.current)fileInput.current.value='';
      setNotice('Icon added to the library and selected. Save the service to apply it.');
    } catch(e){setError(e.message);}finally{setUploading(false);}
  }
  function renderIcon(record,label,size=24) {
    return <ServiceIcon iconKey={record.icon_key} assetId={record.icon_asset_id} category={record.category} label={label} size={size}
      previewUrl={demo?icons.find(i=>i.id===record.icon_asset_id)?.data_url:undefined}/>;
  }
  async function save(event) {
    event.preventDefault(); setError(''); setNotice(''); setBusy(true);
    try {
      const keywords = [...new Set(form.keywords.split(',').map(s => s.trim().toLowerCase()).filter(Boolean))];
      if (!keywords.length || keywords.length > 40 || keywords.some(s => s.length > 80)) throw new Error('Enter 1–40 comma-separated keywords, each at most 80 characters.');
      if (form.icon_key && !serviceIcons.some(([key])=>key===form.icon_key)) throw new Error('Choose an icon from the service icon list.');
      if(form.icon_asset_id&&!icons.some(i=>i.id===form.icon_asset_id))throw new Error('Choose an available uploaded icon.');
      const record = { name: form.name.trim(), category: form.category, keywords, icon_key: form.icon_key || null, icon_asset_id:form.icon_asset_id || null, active: form.active };
      let saved;
      if (demo) saved = { ...record, id: form.id ?? Date.now() };
      else {
        const result = form.id ? await supabase.from('service_definitions').update(record).eq('id', form.id).select().single() : await supabase.from('service_definitions').insert(record).select().single();
        if (result.error) throw result.error;
        saved = result.data;
      }
      const updated = [...rows.filter(r => r.id !== saved.id), saved].sort((a,b) => a.name.localeCompare(b.name));
      if (demo) localStorage.setItem('service-definitions-demo', JSON.stringify(updated));
      setRows(updated); setForm(empty);setNotice('Service saved.');
    } catch (e) { setError(e.message); } finally { setBusy(false); }
  }
  return <>
    <PageHeader title="Services" subtitle="Define service names, categories, icons and search keywords." />
    {demo && <Banner tone="warn">Sample workspace. Changes stay in this browser.</Banner>}
    {error && <Banner tone="danger">{error}</Banner>}
    {notice && <Banner>{notice}</Banner>}
    <section className="panel" style={{padding:16,marginBottom:16}} aria-label="Custom icon library">
      <h2>Upload custom icon</h2>
      <p>Upload a PNG or WebP up to 2 MB. Icons are resized to 128 × 128 and can be reused across services. Uploaded icons are public; use artwork you have permission to publish.</p>
      <div style={{display:'flex',flexWrap:'wrap',alignItems:'center',gap:12}}>
        <label>Icon name<input value={iconName} maxLength={60} onChange={e=>setIconName(e.target.value)} disabled={uploading||preparing||busy}/></label>
        <label>Icon image<input ref={fileInput} type="file" accept="image/png,image/webp" onChange={selectImage} disabled={uploading||preparing||busy}/></label>
        {prepared&&<img src={prepared.dataUrl} width={48} height={48} alt="Upload preview" style={{objectFit:'contain'}}/>}
        <Button type="button" onClick={uploadIcon} disabled={!prepared||iconName.trim().length<2||uploading||preparing||busy||loading}>
          {preparing?'Preparing…':uploading?'Uploading…':'Upload icon'}
        </Button>
      </div>
    </section>
    <form onSubmit={save} className="toolbar" style={{flexWrap:'wrap', alignItems:'end'}}>
      <label>Service name<input required minLength={2} maxLength={80} value={form.name} onChange={e=>setForm({...form,name:e.target.value})}/></label>
      <label htmlFor="service-category">Category</label><select id="service-category" value={form.category} onChange={e=>setForm({...form,category:e.target.value})}>{categories.map(c=><option key={c}>{c}</option>)}</select>
      <label htmlFor="service-icon">Service icon</label>
      <select id="service-icon" disabled={busy||uploading} value={form.icon_asset_id ? `custom:${form.icon_asset_id}` : form.icon_key || ''} onChange={e=>setForm({...form,icon_key:e.target.value.startsWith('custom:')?'':e.target.value,icon_asset_id:e.target.value.startsWith('custom:')?e.target.value.slice(7):null})}>
        <option value="">Category default</option>
        {serviceIcons.map(([key,label])=><option key={key} value={key}>{label}</option>)}
        {icons.length>0&&<optgroup label="Uploaded icons">{icons.map(icon=><option key={icon.id} value={`custom:${icon.id}`}>{icon.label}</option>)}</optgroup>}
      </select>
      <span style={{display:'inline-flex',alignItems:'center',gap:8,padding:8}}>
        {renderIcon(form,'Service icon preview',32)}
        {form.icon_asset_id?icons.find(i=>i.id===form.icon_asset_id)?.label:serviceIcons.find(([key])=>key===resolveServiceIcon(form.icon_key,form.category))?.[1]}
      </span>
      <label>Search keywords (comma separated)<input required placeholder="water, sink, pipe, plumber" value={form.keywords} onChange={e=>setForm({...form,keywords:e.target.value})}/></label>
      <label><input type="checkbox" checked={form.active} onChange={e=>setForm({...form,active:e.target.checked})}/> Active</label>
      <Button type="submit" disabled={busy || loading || uploading || preparing}>{busy ? 'Saving…' : form.id ? 'Save service' : 'Create service'}</Button>
      {form.id && <Button type="button" disabled={busy||uploading} onClick={()=>setForm(empty)}>Cancel edit</Button>}
    </form>
    {loading ? <p>Loading services…</p> : <DataTable rows={rows} empty="No services yet. Create a service above." columns={[
      {key:'icon',header:'Icon',render:r=>renderIcon(r,`${r.name} icon`)},
      {key:'name',header:'Service',render:r=>r.name}, {key:'category',header:'Category',render:r=>r.category},
      {key:'keywords',header:'Keywords',render:r=>r.keywords.join(', ')},
      {key:'active',header:'Status',render:r=>r.active?'Active':'Inactive'},
      {key:'edit',header:'Edit',render:r=><Button disabled={busy||uploading} onClick={()=>setForm({...r,icon_key:r.icon_key || '',keywords:r.keywords.join(', ')})}>Edit {r.name}</Button>},
    ]}/>}
  </>;
}
