import type { Metadata, Viewport } from 'next';
import { Bricolage_Grotesque, Inter } from 'next/font/google';
import './globals.css';

// Before the page paints: dark only if this visitor chose it last time (ThemeToggle). Light otherwise.
const applySavedTheme = `try{if(localStorage.getItem('foundhive-theme')==='dark')document.documentElement.dataset.theme='dark'}catch(e){}`;

const display = Bricolage_Grotesque({
  subsets: ['latin'],
  variable: '--font-display',
  display: 'swap',
});

const text = Inter({
  subsets: ['latin'],
  variable: '--font-text',
  display: 'swap',
});

export const metadata: Metadata = {
  metadataBase: new URL(process.env.NEXT_PUBLIC_SITE_URL ?? 'http://localhost:3000'),
  title: 'FoundHive · Lost property that finds its owners',
  description:
    'FoundHive puts your lost property box online. One QR code, a searchable box, claims checked against details only the owner knows, and hand-over with a pickup code.',
  openGraph: {
    title: 'FoundHive · Lost property that finds its owners',
    description: 'One QR code turns your lost property box into a searchable, claimable box. Join the waitlist.',
    images: ['/images/flatlay.webp'],
  },
};

export const viewport: Viewport = {
  themeColor: '#FFFFFF',
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="en-GB" className={`${display.variable} ${text.variable}`} suppressHydrationWarning>
      <head>
        <script dangerouslySetInnerHTML={{ __html: applySavedTheme }} />
      </head>
      <body>{children}</body>
    </html>
  );
}
