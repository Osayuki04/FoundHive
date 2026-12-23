import Image from 'next/image';
import { ArrowUpRight } from 'lucide-react';
import { EmailStart } from '@/components/EmailStart';
import { Logo } from '@/components/Logo';
import { Nav } from '@/components/Nav';
import { StoreWall } from '@/components/StoreWall';
import { VisitorSteps } from '@/components/VisitorSteps';
import { WaitlistForm } from '@/components/Waitlist';

// Every phone on this page is a real screenshot of the FoundHive app, showing sample places and items.

export default function Home() {
  return (
    <>
      <Nav />
      <main id="top">
        <Hero />
        <Places />
        <How />
        <Visitors />
        <Faq />
        <Waitlist />
      </main>
      <Footer />
    </>
  );
}

/** Two lines, the email box, then a wall of real app screens. */
function Hero() {
  return (
    <section className="hero" aria-labelledby="hero-title">
      <h1 id="hero-title" className="hero__title">
        Lost property
        <span>that finds its owners</span>
      </h1>
      <EmailStart />
      <StoreWall />
    </section>
  );
}

const PLACES = [
  { src: 'library', name: 'Libraries', alt: 'A blue umbrella and reading glasses left on a library table' },
  { src: 'gym', name: 'Gyms', alt: 'Headphones and a water bottle left on a changing room bench' },
  { src: 'hotel', name: 'Hotels', alt: 'A phone charger and a key card left on a hotel reception desk' },
  { src: 'stadium', name: 'Stadiums', alt: 'A pink scarf left on an empty stadium seat' },
  { src: 'station', name: 'Trains', alt: 'A navy backpack left on a train seat' },
  { src: 'school', name: 'Schools', alt: 'A lunchbox and a pencil case left on a classroom desk' },
] as const;

/** After Front's "Our culture": a centred title over a photo grid, tall pictures at the sides, a caption under each. */
function Places() {
  return (
    <section className="places" id="places" aria-labelledby="places-title">
      <h2 id="places-title" className="places__title">
        Left everywhere
      </h2>
      <ul className="places__grid">
        {PLACES.map((place) => (
          <li key={place.src} className={`place place--${place.src}`}>
            <div className="place__photo">
              <Image src={`/images/places/${place.src}.webp`} alt={place.alt} fill sizes="(max-width: 760px) 46vw, 300px" />
            </div>
            <p className="place__caption">
              <strong>{place.name}</strong>
            </p>
          </li>
        ))}
      </ul>
    </section>
  );
}

const STEPS = [
  {
    n: '01',
    title: 'Scan the poster where you lost it',
    body: 'Every desk puts one up. Point your camera at it.',
    photo: { src: '/images/photos/scan-hand.webp', alt: 'A hand holding a phone open on FoundHive’s Scan the poster screen' },
  },
  {
    n: '02',
    title: 'See the whole box, in photos',
    body: 'Everything handed in, with where and when. No forms, no phone calls.',
    photo: { src: '/images/photos/cafe-phone.webp', alt: 'A man in a café looking through his phone' },
    screen: { src: '/screens/store/box.webp', alt: 'The app showing a sample library’s box as a grid of photos' },
  },
  {
    n: '03',
    title: 'Say it’s yours. Pick it up.',
    body: 'Describe it, get a pickup code, show it at the desk.',
    photo: { src: '/images/photos/smiling-phone.webp', alt: 'A woman smiling at her phone' },
  },
] as const;

/** After Function’s: a big title, then one card per step that stacks as you scroll — words left, photo right. */
function How() {
  return (
    <section className="how" id="how" aria-labelledby="how-title">
      <h2 id="how-title" className="how__title">
        How it <em>works</em>
      </h2>
      <ol className="how__steps">
        {STEPS.map((step) => (
          <li key={step.n} className="step">
            <div className="step__text">
              <h3 className="step__title">{step.title}</h3>
              <p className="step__body">{step.body}</p>
              {step.n === '03' && (
                <a className="button button--dark step__cta" href="#waitlist">
                  Join the waitlist
                </a>
              )}
            </div>
            <div className="step__photo">
              <Image src={step.photo.src} alt={step.photo.alt} fill sizes="(max-width: 860px) 92vw, 560px" />
              {'screen' in step && (
                <div className="step__screen">
                  <Image src={step.screen.src} alt={step.screen.alt} width={600} height={1301} sizes="180px" />
                </div>
              )}
            </div>
          </li>
        ))}
      </ol>
    </section>
  );
}

/** After ElevenReader’s: three steps on the left, a phone on the right that shows the one you pick. */
function Visitors() {
  return (
    <section className="visitors" id="visitors" aria-labelledby="visitors-title">
      <h2 id="visitors-title" className="section-title">
        For visitors, it’s quick
      </h2>
      <VisitorSteps />
    </section>
  );
}

const QUESTIONS = [
  { q: 'When can we start?', a: 'We open to desks in small groups. Join the waitlist.' },
  { q: 'What will it cost?', a: 'Prices aren’t set yet. The waitlist hears first.' },
  { q: 'Do visitors need an account?', a: 'Not to look. Only to claim.' },
  { q: 'How do you stop the wrong person claiming?', a: 'Staff keep private details visitors never see. Pickup needs a code and photo ID.' },
];

/** After metic's: a big title and one line on the left; numbered questions that open with a + on the right. */
function Faq() {
  return (
    <section className="faq" id="faq" aria-labelledby="faq-title">
      <div className="faq__head">
        <h2 id="faq-title" className="faq__title">
          Before you ask.
        </h2>
      </div>
      <div className="faq__list">
        {QUESTIONS.map(({ q, a }, i) => (
          <details key={q} className="question" open={i === 0}>
            <summary>
              <span className="question__n" aria-hidden="true">
                {String(i + 1).padStart(2, '0')}
              </span>
              <span className="question__q">{q}</span>
            </summary>
            <p>{a}</p>
          </details>
        ))}
      </div>
    </section>
  );
}

/** After Base’s: a phone in hand on one side; title, one line and the email box on the other. */
function Waitlist() {
  return (
    <section className="waitlist" id="waitlist" aria-labelledby="waitlist-title">
      <div className="waitlist__photo">
        <Image src="/images/photos/phone-modern.webp" alt="A hand holding a phone open on FoundHive’s home screen" fill sizes="(max-width: 860px) 92vw, 520px" />
      </div>
      <div className="waitlist__side">
        <h2 id="waitlist-title" className="waitlist__title">
          Get on the waitlist
        </h2>
        <WaitlistForm />
      </div>
    </section>
  );
}

function Footer() {
  return (
    <footer className="footer">
      <div className="footer__top">
        <Logo />
        <ul className="footer__links">
          <li>
            <a href="#how">How it works</a>
          </li>
          <li>
            <a href="#faq">Questions</a>
          </li>
          <li>
            <a href="#waitlist">
              Join the waitlist <ArrowUpRight size={15} strokeWidth={2.4} aria-hidden="true" />
            </a>
          </li>
        </ul>
      </div>
      <p className="footer__word" aria-hidden="true">
        FoundHive
      </p>
      <p className="footer__small">© 2026 FoundHive. The institution, people and items shown are examples.</p>
    </footer>
  );
}
