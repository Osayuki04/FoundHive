// Small helpers for showing things to people.

/** "2026-12-02" becomes "2 Dec 2026". */
export function formatDate(iso: string | null | undefined): string {
  if (!iso) {
    return '';
  }
  const date = new Date(iso.length === 10 ? `${iso}T12:00:00` : iso);
  return date.toLocaleDateString('en-GB', { day: 'numeric', month: 'short', year: 'numeric' });
}

/** "ELECTRONICS" becomes "Electronics". */
export function nice(word: string): string {
  return word.charAt(0) + word.slice(1).toLowerCase();
}

/** Today as "2026-12-06", the format the server wants for dates. */
export function today(): string {
  const now = new Date();
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}
