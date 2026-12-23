import { Menu } from 'lucide-react';
import { Logo } from './Logo';
import { ThemeToggle } from './ThemeToggle';

const links = [
  { href: '#how', label: 'How it works' },
  { href: '#faq', label: 'Questions' },
];

export function Nav() {
  return (
    <header className="nav-wrap">
      <nav className="nav" aria-label="Main">
        <a href="#top" className="nav__home" aria-label="FoundHive, back to the top">
          <Logo />
        </a>
        <ul className="nav__links">
          {links.map((link) => (
            <li key={link.href}>
              <a href={link.href}>{link.label}</a>
            </li>
          ))}
        </ul>
        <ThemeToggle />
        <a href="#waitlist" className="button button--dark button--small">
          Join the waitlist
        </a>
        <details className="nav__more">
          <summary aria-label="Open the menu">
            <Menu size={20} strokeWidth={2.2} aria-hidden="true" />
          </summary>
          <ul>
            {links.map((link) => (
              <li key={link.href}>
                <a href={link.href}>{link.label}</a>
              </li>
            ))}
            <li className="nav__more-join">
              <a href="#waitlist">Join the waitlist</a>
            </li>
          </ul>
        </details>
      </nav>
    </header>
  );
}
