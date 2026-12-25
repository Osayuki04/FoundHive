// Small helpers for showing things to people.

/** "2026-12-02" becomes "2 Dec 2026". */
export function formatDate(iso: string | null | undefined): string {
  if (!iso) {
    return '';
  }
  const date = new Date(iso.length === 10 ? `${iso}T12:00:00` : iso);
  return date.toLocaleDateString('en-GB', { day: 'numeric', month: 'short', year: 'numeric' });
}

/** "ELECTRONICS" becomes "Electronics", "HANDED_TO_POLICE" becomes "Handed to police". */
export function nice(word: string): string {
  return (word.charAt(0) + word.slice(1).toLowerCase()).replace(/_/g, ' ');
}

/** Today as "2026-12-06", the format the server wants for dates. */
export function today(): string {
  const now = new Date();
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

/** The day n days ago, like today(): "2026-11-29". */
export function daysBefore(n: number): string {
  const day = new Date();
  day.setDate(day.getDate() - n);
  const pad = (x: number) => String(x).padStart(2, '0');
  return `${day.getFullYear()}-${pad(day.getMonth() + 1)}-${pad(day.getDate())}`;
}

/** "2026-12-02" becomes "2 Dec". */
export function shortDate(iso: string | null | undefined): string {
  if (!iso) {
    return '';
  }
  const date = new Date(iso.length === 10 ? `${iso}T12:00:00` : iso);
  return date.toLocaleDateString('en-GB', { day: 'numeric', month: 'short' });
}

/** How long ago a day was, the way people say it: "Today", "Yesterday", "3 days ago", "2 weeks ago". */
export function daysAgo(iso: string | null | undefined, now: Date = new Date()): string {
  if (!iso) {
    return '';
  }
  const then = new Date(iso.length === 10 ? `${iso}T12:00:00` : iso);
  const midday = new Date(now.getFullYear(), now.getMonth(), now.getDate(), 12);
  const days = Math.round((midday.getTime() - then.getTime()) / 86_400_000);
  if (days <= 0) return 'Today';
  if (days === 1) return 'Yesterday';
  if (days < 14) return `${days} days ago`;
  if (days < 60) return `${Math.floor(days / 7)} weeks ago`;
  return formatDate(iso);
}
