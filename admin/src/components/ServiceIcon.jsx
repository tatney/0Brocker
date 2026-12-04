// Same bundled Unicons paths as the shared app; provenance is in docs/MAP-PROVIDERS.md.
import paths from '../data/service-icon-paths.json';
import {useState} from 'react';
import {serviceIconAssetUrl} from '../lib/supabase.js';

export const serviceIcons = [
  ['brush-alt','Broom'], ['wrench','Wrench'], ['water','Water drop'], ['bolt','Lightning bolt'],
  ['paint-tool','Paint roller'], ['setting','Tools'], ['truck','Moving truck'], ['drill','Drill'],
  ['snowflake','Snowflake'], ['bug','Pest'], ['trees','Trees'], ['bed-double','Furniture'],
  ['user','Person'], ['car-wash','Car'], ['plug','Plug'], ['restaurant','Chef'], ['constructor','Construction'],
];
const defaults = {CLEANING:'brush-alt',PLUMBING:'wrench',ELECTRICAL:'bolt',PAINTING:'paint-tool',
  REPAIRS:'setting',MOVING:'truck',CARPENTRY:'drill',AC_REPAIR:'snowflake',PEST_CONTROL:'bug',
  GARDENING:'trees',INTERIOR_DESIGN:'bed-double',BEAUTY:'user',AUTOMOTIVE:'car-wash',
  APPLIANCE:'plug',CHEF:'restaurant',WELDING:'constructor'};
export function resolveServiceIcon(iconKey, category) {
  return serviceIcons.some(([key])=>key===iconKey) ? iconKey : defaults[category] || 'wrench';
}
export function ServiceIcon({iconKey, assetId, previewUrl, category, label, size=24}) {
  const [failed,setFailed]=useState(null);
  const image=previewUrl || serviceIconAssetUrl(assetId);
  if(image && failed!==image)return <img src={image} width={size} height={size} alt={label || ''}
    style={{objectFit:'contain'}} onError={()=>setFailed(image)}/>;
  const key=resolveServiceIcon(iconKey,category);
  return <svg viewBox="0 0 24 24" width={size} height={size} fill={key==='water'?'none':'currentColor'}
    stroke={key==='water'?'currentColor':undefined} strokeWidth={key==='water'?1.8:undefined}
    role={label?'img':undefined} aria-label={label} aria-hidden={label?undefined:true} focusable="false">
    {paths[key].map((d,i)=><path key={i} d={d}/>)}</svg>;
}
