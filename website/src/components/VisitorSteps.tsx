'use client';

import Image from 'next/image';
import { useRef, useState } from 'react';

const STEPS = [
  {
    title: 'Open the app',
    src: '/screens/store/onboarding.webp',
    alt: 'The app’s welcome screen: Lost it? Find it on FoundHive',
  },
  {
    title: 'Sign up in seconds',
    src: '/screens/store/signup.webp',
    alt: 'Create account with Google, Microsoft or email',
  },
  {
    title: 'Claim in one tap',
    src: '/screens/store/keys.webp',
    alt: 'A sample set of car keys with a This is mine button',
  },
];

/** Steps on the left; the phone on the right shows whichever step is picked. */
export function VisitorSteps() {
  const [active, setActive] = useState(0);
  const list = useRef<HTMLOListElement>(null);

  // On a phone the steps are a row you swipe; the phone shows whichever step is in view.
  function onSwipe() {
    const el = list.current;
    const first = el?.firstElementChild as HTMLElement | null;
    if (!el || !first || el.scrollWidth <= el.clientWidth) return;
    const step = Math.round(el.scrollLeft / (first.offsetWidth + 12));
    setActive(Math.max(0, Math.min(STEPS.length - 1, step)));
  }

  return (
    <div className="vsteps">
      <ol ref={list} className="vsteps__list" onScroll={onSwipe}>
        {STEPS.map((step, i) => (
          <li key={step.title}>
            <button
              type="button"
              className="vstep"
              aria-pressed={i === active}
              onClick={() => setActive(i)}
              onMouseEnter={() => setActive(i)}
              onFocus={() => setActive(i)}
            >
              <span className="vstep__title">{step.title}</span>
            </button>
          </li>
        ))}
      </ol>
      <div className="vsteps__phone">
        {STEPS.map((step, i) => (
          <Image
            key={step.src}
            src={step.src}
            alt={step.alt}
            width={600}
            height={1301}
            sizes="(max-width: 860px) 70vw, 300px"
            className={i === active ? 'is-shown' : undefined}
            aria-hidden={i !== active}
          />
        ))}
      </div>
    </div>
  );
}
