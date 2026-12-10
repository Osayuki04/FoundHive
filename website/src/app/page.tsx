import Image from 'next/image';
import { LockKeyhole } from 'lucide-react';
import { EmailStart } from '@/components/EmailStart';
import { HalftoneQr } from '@/components/HalftoneQr';
import { Logo } from '@/components/Logo';
import { Nav } from '@/components/Nav';
import { SampleBox } from '@/components/SampleBox';
import { WaitlistForm } from '@/components/Waitlist';

const SITE = process.env.NEXT_PUBLIC_SITE_URL ?? 'http://localhost:3000';

export default function Home() {
  return (
    <>
      <Nav />
      <main id="top">
        <Hero />
        <Stage />
        <Problem />
        <HowItWorks />
        <Features />
        <Visitors />
        <Faq />
        <Waitlist />
      </main>
      <Footer />
    </>
  );
}

function Hero() {
  return (
    <section className="hero" aria-labelledby="hero-title">
      <h1 id="hero-title" className="hero__title">
        Lost property that finds its owners
      </h1>
      <p className="hero__lede">
        FoundHive puts your lost property box online. Visitors scan one QR code to see what’s been handed in, prove what’s
        theirs, and collect it with a pickup code.
      </p>
      <EmailStart />
      <p className="hero__note">For libraries, campuses, gyms, hotels and venues. Opening to desks in small groups.</p>
    </section>
  );
}

/** The mechanism in one picture: the poster on the wall, and the box it opens. */
function Stage() {
  return (
    <section className="stage" aria-label="Try a sample box">
      <div className="stage__poster">
        <div className="poster">
          <p className="poster__place">Riverside University Library</p>
          <p className="poster__title">Lost something here?</p>
          <HalftoneQr value={`${SITE}/#waitlist`} size={180} label="QR code. It opens the FoundHive waitlist." />
          <p className="poster__code">
            Or type the box code <strong>K7P2QX</strong>
          </p>
        </div>
        <p className="stage__caption">The poster goes up by the desk.</p>
      </div>
      <div className="stage__box">
        <SampleBox />
        <p className="stage__caption stage__caption--light">Scanning it opens the box. This one is a sample. Search it.</p>
      </div>
    </section>
  );
}

function Problem() {
  return (
    <section className="problem" aria-labelledby="problem-title">
      <h2 id="problem-title" className="problem__title">
        Most lost property never leaves the box.
      </h2>
      <div className="problem__body">
        <p>
          The owner doesn’t know it was handed in. The desk doesn’t know who to tell. So it sits in a cupboard until someone clears
          it out.
        </p>
        <p>FoundHive makes the box something people can search from their phone, without making it easy to walk off with someone else’s wallet.</p>
      </div>
    </section>
  );
}

function HowItWorks() {
  return (
    <section className="how" id="how" aria-labelledby="how-title">
      <h2 id="how-title" className="section-title">
        How it works
      </h2>

      <div className="row">
        <div className="row__copy">
          <h3 className="row__title">Staff log what’s handed in</h3>
          <p>
            A photo, a category and where it turned up. Then a private note with what only the owner would know: initials on a
            handle, what’s inside the bag. Visitors never see it.
          </p>
        </div>
        <div className="row__art">
          <div className="phone">
            <p className="phone__bar">Add a found item</p>
            <div className="phone__chips" aria-hidden="true">
              <span className="chip">Electronics</span>
              <span className="chip is-on">Accessory</span>
              <span className="chip">Keys</span>
              <span className="chip">Bag</span>
            </div>
            <div className="phone__field">
              <span>What is it?</span>
              <strong>Blue umbrella, wooden handle</strong>
            </div>
            <div className="phone__field">
              <span>Where was it found?</span>
              <strong>Level 2 study area</strong>
            </div>
            <div className="phone__field phone__field--private">
              <span>
                <LockKeyhole size={13} strokeWidth={2.4} aria-hidden="true" /> Private. Only staff see this
              </span>
              <strong>Initials J.K. carved near the top</strong>
            </div>
          </div>
        </div>
      </div>

      <div className="row row--flip">
        <div className="row__copy">
          <h3 className="row__title">Visitors search, then claim</h3>
          <p>
            No account to look. To claim, they sign in with a code sent to their email and describe the item in their own words.
            If it isn’t there yet, they report it lost and get told when something like it is handed in.
          </p>
        </div>
        <div className="row__art">
          <div className="phone">
            <p className="phone__bar">This is mine</p>
            <div className="phone__field">
              <span>Item</span>
              <strong>Blue umbrella, wooden handle</strong>
            </div>
            <div className="phone__field phone__field--tall">
              <span>Describe something only the owner would know</span>
              <strong>It has J.K. scratched in near the top of the handle. One spoke is bent.</strong>
            </div>
            <span className="phone__button">Send claim</span>
          </div>
        </div>
      </div>

      <div className="row">
        <div className="row__copy">
          <h3 className="row__title">You check it’s theirs, then hand it over</h3>
          <p>
            Put their description next to your private note. Approve it, or turn it down with a reason. Approved claimants get a
            six-digit pickup code, and they show it with photo ID at the desk.
          </p>
        </div>
        <div className="row__art">
          <div className="review">
            <p className="review__who">
              <strong>Amara N.</strong> claims the blue umbrella
            </p>
            <dl className="review__pair">
              <div>
                <dt>They said</dt>
                <dd>“J.K. scratched in near the top of the handle.”</dd>
              </div>
              <div className="review__private">
                <dt>Your note</dt>
                <dd>Initials J.K. carved near the top</dd>
              </div>
            </dl>
            <div className="review__actions" aria-hidden="true">
              <span className="button button--dark button--small">Approve</span>
              <span className="button button--ghost button--small">Turn down</span>
            </div>
          </div>
          <div className="ticket" aria-label="Pickup code 482 719">
            <span>Pickup code</span>
            <strong>482 719</strong>
          </div>
        </div>
      </div>
    </section>
  );
}

function Features() {
  return (
    <section className="features" id="features" aria-labelledby="features-title">
      <h2 id="features-title" className="section-title">
        Also in the box
      </h2>
      <div className="grid">
        <article className="tile tile--navy">
          <h3 className="tile__title">Lost reports meet found items</h3>
          <p className="tile__body">When something handed in looks like something reported lost, the desk hears about it.</p>
          <div className="match" aria-hidden="true">
            <p>
              <span>Reported lost, Tue</span>Blue umbrella, wooden handle
            </p>
            <p className="match__found">
              <span>Handed in, Wed</span>Umbrella, blue, Level 2
            </p>
          </div>
        </article>

        <article className="tile tile--pink">
          <h3 className="tile__title">Two claims, one wallet</h3>
          <p className="tile__body">When more than one person claims an item, it’s flagged, so you compare both before anything leaves the desk.</p>
        </article>

        <article className="tile tile--mist">
          <h3 className="tile__title">Nothing sits forever</h3>
          <p className="tile__body">
            Every item has a keep-until date. Overdue items are flagged each night, and you record whether each one was returned,
            donated or thrown away.
          </p>
        </article>

        <article className="tile tile--outline">
          <h3 className="tile__title">Every desk, one account</h3>
          <p className="tile__body">Run the library desk and the sports centre from one institution. The owner invites staff by email.</p>
        </article>
      </div>
    </section>
  );
}

function Visitors() {
  return (
    <section className="visitors" id="visitors" aria-labelledby="visitors-title">
      <div className="visitors__photo">
        <Image
          src="/images/flatlay.webp"
          alt="Keys, earbuds, a wallet, glasses, a scarf and a water bottle laid out on a cyan background"
          fill
          sizes="(max-width: 900px) 100vw, 50vw"
        />
      </div>
      <div className="visitors__copy">
        <h2 id="visitors-title" className="section-title">
          For the person who lost it
        </h2>
        <p>
          They don’t need to ring the desk, or come in to look. They scan the poster, search by word or category, and claim it if
          it’s there.
        </p>
        <p>
          They see your updates in the FoundHive app, and can download or delete what we hold about them whenever they like.
        </p>
      </div>
    </section>
  );
}

const QUESTIONS = [
  {
    q: 'When can we start?',
    a: 'We’re opening to desks in small groups. Join the waitlist and we’ll email you when your place is ready.',
  },
  {
    q: 'What will it cost?',
    a: 'Prices aren’t set yet. People on the waitlist will hear first.',
  },
  {
    q: 'Do visitors need an account?',
    a: 'Not to look. They sign in with an emailed code only when they claim something or report it lost.',
  },
  {
    q: 'How do you stop the wrong person claiming?',
    a: 'Staff keep private details that visitors never see, and compare them with the claimant’s description. At hand-over the claimant shows a six-digit pickup code and photo ID.',
  },
  {
    q: 'Is our data kept apart from other institutions?',
    a: 'Yes. Each institution only ever sees its own items, claims and staff. Pickup codes are stored scrambled, not as plain numbers.',
  },
  {
    q: 'Can several desks share one account?',
    a: 'Yes. One institution can run several desks, and the owner invites staff by email.',
  },
];

function Faq() {
  return (
    <section className="faq" id="faq" aria-labelledby="faq-title">
      <h2 id="faq-title" className="section-title">
        Questions
      </h2>
      <div className="faq__list">
        {QUESTIONS.map(({ q, a }) => (
          <details key={q} className="question">
            <summary>{q}</summary>
            <p>{a}</p>
          </details>
        ))}
      </div>
    </section>
  );
}

function Waitlist() {
  return (
    <section className="waitlist" id="waitlist" aria-labelledby="waitlist-title">
      <div className="waitlist__copy">
        <h2 id="waitlist-title" className="waitlist__title">
          Join the waitlist
        </h2>
        <p>Tell us where your lost property lives. When your place opens, you get your own box, its QR poster, and staff accounts for your team.</p>
      </div>
      <div className="waitlist__card">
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
            <a href="#visitors">For visitors</a>
          </li>
          <li>
            <a href="#faq">Questions</a>
          </li>
          <li>
            <a href="#waitlist">Join the waitlist</a>
          </li>
        </ul>
      </div>
      <p className="footer__small">© 2026 FoundHive. The institution, people and items shown are examples.</p>
    </footer>
  );
}
