export function hasMapCoordinates(row) {
  return typeof row.lat==='number'&&typeof row.lng==='number'&&Number.isFinite(row.lat)&&Number.isFinite(row.lng)&&Math.abs(row.lat)<=90&&Math.abs(row.lng)<=180&&!(row.lat===0&&row.lng===0);
}
export function osmEmbedUrl(row) {
  if(!hasMapCoordinates(row))throw new Error('Valid map coordinates are required');
  const lat=Math.max(-85,Math.min(85,row.lat)),lng=Math.max(-179.98,Math.min(179.98,row.lng));
  return `https://www.openstreetmap.org/export/embed.html?${new URLSearchParams({bbox:[lng-.015,Math.max(-85,lat-.01),lng+.015,Math.min(85,lat+.01)].join(','),layer:'mapnik',marker:`${row.lat},${row.lng}`})}`;
}
