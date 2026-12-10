'use client';

import { ArrowRight } from 'lucide-react';
import { useState } from 'react';

export const PREFILL_EVENT = 'foundhive:prefill-waitlist';

/** The hero's email box. It doesn't send anything: it carries the email down to the full form. */
export function EmailStart() {
  const [email, setEmail] = useState('');

  function start(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    window.dispatchEvent(new CustomEvent(PREFILL_EVENT, { detail: email.trim() }));
    document.getElementById('waitlist')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }

  return (
    <form className="email-start" onSubmit={start}>
      <label htmlFor="hero-email" className="visually-hidden">
        Your work email
      </label>
      <input
        id="hero-email"
        type="email"
        inputMode="email"
        autoComplete="email"
        placeholder="you@yourdesk.ac.uk"
        value={email}
        onChange={(e) => setEmail(e.target.value)}
      />
      <button type="submit" className="button button--dark">
        Join the waitlist
        <ArrowRight size={18} strokeWidth={2.4} aria-hidden="true" />
      </button>
    </form>
  );
}
