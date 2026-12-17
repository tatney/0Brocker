import { test } from 'node:test';
import assert from 'node:assert/strict';
import { bookingRowAction } from '../src/lib/bookingActions.js';
import { BOOKING_STATUSES } from '../src/lib/metrics.js';

test('live booking rows always lead to evidence review without offering participant mutations', () => {
  for (const status of [...BOOKING_STATUSES, 'QUOTED', 'DISPUTED', 'REVIEW_REQUIRED']) {
    for (const is_paid of [true, false]) {
      const action = bookingRowAction('live', { status, is_paid });
      assert.equal(action.label, 'Review evidence');
      assert.equal(action.href, '#/marketplace');
      assert.equal(action.value, undefined);
    }
  }
});

test('demo workflow retains advance actions and hides settled payment actions', () => {
  assert.equal(bookingRowAction('demo', { status: 'ASSIGNED' }).value, 'EN_ROUTE');
  assert.equal(bookingRowAction('demo', { status: 'COMPLETED', is_paid: true }), null);
  assert.equal(bookingRowAction('demo', { status: 'CANCELLED' }), null);
  assert.equal(bookingRowAction('error', { status: 'ASSIGNED' }), null);
});
