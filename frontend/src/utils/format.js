export function formatDate(iso) {
  if (!iso) return 'Never';
  return new Date(iso).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' });
}

/** API dates are UTC; <input type="datetime-local"> works in the user's own time zone. */
export function toLocalInput(iso) {
  if (!iso) return '';
  const date = new Date(iso);
  return new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
}

export const fromLocalInput = (value) => (value ? new Date(value).toISOString() : null);

export function linkStatus(link, now = new Date()) {
  if (!link.active) return 'inactive';
  if (link.expiresAt && new Date(link.expiresAt) <= now) return 'expired';
  return 'active';
}

export function initials(name) {
  const letters = (name || '').trim().split(/\s+/).map((word) => word[0] ?? '');
  return letters.join('').slice(0, 2).toUpperCase() || '?';
}

/** Rounds up to an even 2, 4, 6, 8, 10, 20, 40… so the half-way gridline is a whole number. */
export function niceMax(value) {
  const magnitude = 10 ** Math.floor(Math.log10(Math.max(value, 1)));
  return [2, 4, 6, 8, 10].map((step) => step * magnitude).find((max) => max >= value);
}
