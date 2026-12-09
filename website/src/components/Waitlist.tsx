'use client';

import { ArrowRight, Check, LoaderCircle } from 'lucide-react';
import { useActionState, useEffect, useRef, useState } from 'react';
import { joinWaitlist, type WaitlistState } from '@/app/actions';
import { INSTITUTION_KINDS } from '@/lib/sample';
import { PREFILL_EVENT } from './EmailStart';

const start: WaitlistState = { status: 'idle' };

export function WaitlistForm() {
  const [state, action, pending] = useActionState(joinWaitlist, start);
  const [email, setEmail] = useState('');
  const nameField = useRef<HTMLInputElement>(null);
  const errors = state.fieldErrors ?? {};

  // The hero's email box hands its email to this form.
  useEffect(() => {
    function prefill(event: Event) {
      const given = (event as CustomEvent<string>).detail;
      if (given) setEmail(given);
      window.setTimeout(() => nameField.current?.focus({ preventScroll: true }), 450);
    }
    window.addEventListener(PREFILL_EVENT, prefill);
    return () => window.removeEventListener(PREFILL_EVENT, prefill);
  }, []);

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

  const value = (field: keyof NonNullable<WaitlistState['values']>) => state.values?.[field] ?? '';

  return (
    <form action={action} className="waitlist-form" noValidate>
      <div className="field">
        <label htmlFor="wl-name">Your name</label>
        <input
          ref={nameField}
          id="wl-name"
          name="name"
          autoComplete="name"
          defaultValue={value('name')}
          aria-invalid={Boolean(errors.name)}
          aria-describedby={errors.name ? 'wl-name-error' : undefined}
          placeholder="Sam Okafor"
        />
        {errors.name ? <p id="wl-name-error" className="field__error">{errors.name}</p> : null}
      </div>

      <div className="field">
        <label htmlFor="wl-email">Work email</label>
        <input
          id="wl-email"
          name="email"
          type="email"
          inputMode="email"
          autoComplete="email"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          aria-invalid={Boolean(errors.email)}
          aria-describedby={errors.email ? 'wl-email-error' : undefined}
          placeholder="sam@northgate.ac.uk"
        />
        {errors.email ? <p id="wl-email-error" className="field__error">{errors.email}</p> : null}
      </div>

      <div className="field field--wide">
        <label htmlFor="wl-place">Where do you look after lost property?</label>
        <input
          id="wl-place"
          name="institutionName"
          autoComplete="organization"
          defaultValue={value('institutionName')}
          aria-invalid={Boolean(errors.institutionName)}
          aria-describedby={errors.institutionName ? 'wl-place-error' : undefined}
          placeholder="Northgate University Library"
        />
        {errors.institutionName ? <p id="wl-place-error" className="field__error">{errors.institutionName}</p> : null}
      </div>

      <fieldset className="field field--wide kinds" aria-describedby={errors.institutionKind ? 'wl-kind-error' : undefined}>
        <legend>What sort of place is it?</legend>
        <div className="kinds__list">
          {INSTITUTION_KINDS.map((kind) => (
            <label key={kind.value} className="kind">
              <input type="radio" name="institutionKind" value={kind.value} defaultChecked={value('institutionKind') === kind.value} />
              <span>{kind.label}</span>
            </label>
          ))}
        </div>
        {errors.institutionKind ? <p id="wl-kind-error" className="field__error">{errors.institutionKind}</p> : null}
      </fieldset>

      <div className="honeypot" aria-hidden="true">
        <label htmlFor="wl-website">Leave this empty</label>
        <input id="wl-website" name="website" tabIndex={-1} autoComplete="off" />
      </div>

      <div className="waitlist-form__send field--wide">
        <button type="submit" className="button button--dark button--large" disabled={pending}>
          {pending ? (
            <>
              <LoaderCircle className="spin" size={20} strokeWidth={2.4} aria-hidden="true" />
              Adding you…
            </>
          ) : (
            <>
              Join the waitlist
              <ArrowRight size={20} strokeWidth={2.4} aria-hidden="true" />
            </>
          )}
        </button>
        <p className="waitlist-form__small">We only use your email to tell you when your place is ready.</p>
      </div>
      {state.message ? (
        <p className="form-error field--wide" role="alert">
          {state.message}
        </p>
      ) : null}
    </form>
  );
}
