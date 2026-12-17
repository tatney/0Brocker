import { NEXT_ACTION } from './metrics.js';

export function bookingRowAction(source, row) {
  if (source === 'live') return { kind: 'review', label: 'Review evidence', href: '#/marketplace' };
  if (source !== 'demo' || (row.status === 'COMPLETED' && row.is_paid)) return null;
  const next = NEXT_ACTION[row.status];
  return next ? { kind: 'advance', ...next } : null;
}
