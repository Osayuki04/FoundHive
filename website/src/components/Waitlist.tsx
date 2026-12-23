'use client';

import { ArrowLeft, ArrowRight, Check, LoaderCircle } from 'lucide-react';
import { useActionState, useEffect, useRef, useState } from 'react';
import { joinWaitlist, type WaitlistState } from '@/app/actions';
import { INSTITUTION_KINDS } from '@/lib/sample';
import { PREFILL_EVENT } from './EmailStart';

const start: WaitlistState = { status: 'idle' };
const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

/**
 * The waitlist in three tiny steps instead of one long form: your email, then your name and place,
 * then one tap on what sort of place it is, which sends it. The server action gets the same four
 * fields as before and checks them all again.
 */
export function WaitlistForm() {
  const [state, action, pending] = useActionState(joinWaitlist, start);
  const [step, setStep] = useState(0);
  const [email, setEmail] = useState('');
  const [name, setName] = useState('');
  const [place, setPlace] = useState('');
  const [hint, setHint] = useState<string | null>(null);
  const form = useRef<HTMLFormElement>(null);
  const emailField = useRef<HTMLInputElement>(null);
  const nameField = useRef<HTMLInputElement>(null);
  const errors = state.fieldErrors ?? {};

  // The hero's email box hands its email over and skips to step two.
  useEffect(() => {
    function prefill(event: Event) {
      const given = (event as CustomEvent<string>).detail;
      if (given) setEmail(given);
      if (given && EMAIL.test(given)) {
        setStep(1);
        window.setTimeout(() => nameField.current?.focus({ preventScroll: true }), 450);
      } else {
        window.setTimeout(() => emailField.current?.focus({ preventScroll: true }), 450);
      }
    }
    window.addEventListener(PREFILL_EVENT, prefill);
    return () => window.removeEventListener(PREFILL_EVENT, prefill);
  }, []);

  // When the server sends an answer back, go to the first step with a problem. What was typed stays.
  const [answered, setAnswered] = useState(state);
  if (state !== answered) {
    setAnswered(state);
    if (state.status === 'error') {
      const fe = state.fieldErrors ?? {};
      setStep(fe.email ? 0 : fe.name || fe.institutionName ? 1 : 2);
    }
  }

  if (state.status === 'joined' && state.joinedAs) {
    const first = state.joinedAs.name.split(' ')[0];
    return (
      <div className="joined" role="status">
        <span className="joined__tick">
          <Check size={28} strokeWidth={3} aria-hidden="true" />
        </span>
        <h3 className="joined__title">You’re on the list{first ? `, ${first}` : ''}.</h3>
        <p className="joined__body">
          We’ll write to <strong>{state.joinedAs.email}</strong> when your place is ready.
        </p>
      </div>
    );
  }

  function next(event: React.MouseEvent | React.FormEvent) {
    event.preventDefault();
    if (step === 0) {
      if (!EMAIL.test(email.trim())) {
        setHint('That doesn’t look like an email address.');
        return;
      }
      setHint(null);
      setStep(1);
      window.setTimeout(() => nameField.current?.focus(), 50);
    } else if (step === 1) {
      if (!name.trim() || !place.trim()) {
        setHint(!name.trim() ? 'Tell us your name.' : 'Tell us where you work.');
        return;
      }
      setHint(null);
      setStep(2);
    }
  }

  const shownError = hint ?? (step === 0 ? errors.email : step === 1 ? errors.name ?? errors.institutionName : errors.institutionKind);

  return (
    <form ref={form} action={action} className="wl" noValidate onSubmit={step < 2 ? next : undefined}>
      {/* What the server action reads. The boxes people type in below have no names of their own. */}
      <input type="hidden" name="email" value={email} />
      <input type="hidden" name="name" value={name} />
      <input type="hidden" name="institutionName" value={place} />

      <ol className="wl__dots" aria-label={`Step ${step + 1} of 3`}>
        {[0, 1, 2].map((i) => (
          <li key={i} className={i <= step ? 'is-on' : undefined} />
        ))}
      </ol>

      {step === 0 ? (
        <div className="wl__row">
          <label htmlFor="wl-email" className="visually-hidden">
            Work email
          </label>
          <input
            ref={emailField}
            id="wl-email"
            type="email"
            inputMode="email"
            autoComplete="email"
            placeholder="Your work email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            aria-invalid={Boolean(shownError)}
          />
          <button type="submit" className="button button--dark">
            Join the waitlist
            <ArrowRight size={18} strokeWidth={2.4} aria-hidden="true" />
          </button>
        </div>
      ) : null}

      {step === 1 ? (
        <div className="wl__row wl__row--two">
          <label htmlFor="wl-name" className="visually-hidden">
            Your name
          </label>
          <input ref={nameField} id="wl-name" autoComplete="name" placeholder="Your name" value={name} onChange={(e) => setName(e.target.value)} />
          <label htmlFor="wl-place" className="visually-hidden">
            Where you work
          </label>
          <input
            id="wl-place"
            autoComplete="organization"
            placeholder="Where you work"
            value={place}
            onChange={(e) => setPlace(e.target.value)}
          />
          <button type="submit" className="button button--dark" aria-label="Next">
            <ArrowRight size={18} strokeWidth={2.4} aria-hidden="true" />
          </button>
        </div>
      ) : null}

      {step === 2 ? (
        <fieldset className="wl__kinds" disabled={pending}>
          <legend className="wl__legend">What sort of place?</legend>
          <div className="wl__chips">
            {INSTITUTION_KINDS.map((kind) => (
              <label key={kind.value} className="wl__chip">
                <input type="radio" name="institutionKind" value={kind.value} onChange={() => form.current?.requestSubmit()} />
                <span>{kind.label}</span>
              </label>
            ))}
          </div>
        </fieldset>
      ) : null}

      <div className="honeypot" aria-hidden="true">
        <label htmlFor="wl-website">Leave this empty</label>
        <input id="wl-website" name="website" tabIndex={-1} autoComplete="off" />
      </div>

      <div className="wl__foot">
        {step > 0 && !pending ? (
          <button type="button" className="wl__back" onClick={() => { setHint(null); setStep(step - 1); }}>
            <ArrowLeft size={15} strokeWidth={2.4} aria-hidden="true" />
            Back
          </button>
        ) : null}
        {pending ? (
          <span className="wl__sending">
            <LoaderCircle className="spin" size={16} strokeWidth={2.4} aria-hidden="true" />
            Adding you…
          </span>
        ) : shownError ? (
          <span className="wl__error" role="alert">
            {shownError}
          </span>
        ) : state.message ? (
          <span className="wl__error" role="alert">
            {state.message}
          </span>
        ) : null}
      </div>
    </form>
  );
}
