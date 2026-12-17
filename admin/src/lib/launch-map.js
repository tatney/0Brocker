export const CAPABILITIES = ['PROPERTIES','CLEANING','PLUMBING','ELECTRICAL','PAINTING','REPAIRS','MOVING','CARPENTRY','AC_REPAIR','PEST_CONTROL','GARDENING','INTERIOR_DESIGN','BEAUTY','AUTOMOTIVE','APPLIANCE','CHEF','WELDING'];
export const label = value => value.toLowerCase().replaceAll('_',' ').replace(/^./,c=>c.toUpperCase());
export function world([lng,lat],zoom) {
 const size=256*2**zoom, sin=Math.sin(Math.max(-85,Math.min(85,lat))*Math.PI/180);
 return [(lng+180)/360*size,(.5-Math.log((1+sin)/(1-sin))/(4*Math.PI))*size];
}
export function coordinate([x,y],zoom) {
 const size=256*2**zoom;
 return [x/size*360-180,Math.atan(Math.sinh(Math.PI*(1-2*y/size)))*180/Math.PI];
}
export function importBoundary(text) {
 const parsed=JSON.parse(text),geometry=parsed.type==='Feature'?parsed.geometry:parsed;
 let points;
 if(Array.isArray(parsed))points=parsed;
 else {
  if(geometry.type!=='Polygon'||geometry.coordinates.length!==1)throw Error('Use one Polygon without holes.');
  points=geometry.coordinates[0];
  if(JSON.stringify(points[0])===JSON.stringify(points.at(-1)))points=points.slice(0,-1);
 }
 if(points.length<3||points.length>200||points.some(p=>!Array.isArray(p)||p.length!==2||!p.every(Number.isFinite)||Math.abs(p[0])>180||Math.abs(p[1])>85))throw Error('Use 3–200 longitude, latitude points.');
 return points;
}
