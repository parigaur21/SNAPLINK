import { describe, expect, it } from 'vitest';
import { fromLocalInput, initials, linkStatus, niceMax, toLocalInput } from '../utils/format';

describe('linkStatus', () => {
  const now = new Date('2026-06-01T00:00:00Z');
  it.each([
    [{ active: true, expiresAt: null }, 'active'],
    [{ active: true, expiresAt: '2026-06-02T00:00:00Z' }, 'active'],
    [{ active: true, expiresAt: '2026-05-31T00:00:00Z' }, 'expired'],
    [{ active: false, expiresAt: '2026-05-31T00:00:00Z' }, 'inactive'],
  ])('%o is %s', (link, expected) => expect(linkStatus(link, now)).toBe(expected));
});

it('converts between UTC and the local date input without shifting the time', () => {
  expect(fromLocalInput(toLocalInput('2026-06-01T10:30:00Z'))).toBe('2026-06-01T10:30:00.000Z');
  expect(fromLocalInput('')).toBeNull();
});

it('builds initials from untidy names', () => {
  expect(initials('  pari   gaur ')).toBe('PG');
  expect(initials(undefined)).toBe('?');
});

it.each([[0, 2], [1, 2], [3, 4], [9, 10], [11, 20], [101, 200]])('chart scale for %i is %i', (value, max) => {
  expect(niceMax(value)).toBe(max);
});
