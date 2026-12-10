// The hive cell with one found thing in it.
export function LogoMark({ size = 28 }: { size?: number }) {
  return (
    <svg width={size} height={size} viewBox="0 0 32 32" aria-hidden="true" focusable="false">
      <path d="M16 2.5 27.7 9.25v13.5L16 29.5 4.3 22.75V9.25L16 2.5Z" fill="var(--navy)" />
      <path d="M16 8.6 22.4 12.3v7.4L16 23.4 9.6 19.7v-7.4L16 8.6Z" fill="var(--paper)" />
      <circle cx="16" cy="16" r="3.4" fill="var(--cyan)" />
      <circle cx="24.6" cy="7.2" r="3.2" fill="var(--pink)" stroke="var(--paper)" strokeWidth="1.6" />
    </svg>
  );
}

export function Logo() {
  return (
    <span className="logo">
      <LogoMark />
      <span className="logo__word">FoundHive</span>
    </span>
  );
}
