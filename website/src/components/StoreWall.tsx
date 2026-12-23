import Image from 'next/image';

// App Store style cards: a colour, a few words, and a real screenshot of the FoundHive app
// (sample places and items). Four columns drift up and down in turn; with reduced motion they stay put.

type Shot = { src: string; caption: string; tone: 'cyan' | 'navy' | 'pink' | 'mist' | 'night'; alt: string };

const COLUMNS: Shot[][] = [
  [
    { src: 'onboarding', caption: 'Lost it? Find it', tone: 'cyan', alt: 'The FoundHive welcome screen with lost items on a blue table' },
    { src: 'keys', caption: 'Spot yours', tone: 'mist', alt: 'A sample set of car keys with a blue fob, found at a station' },
    { src: 'claims', caption: 'Track your claims', tone: 'navy', alt: 'The claims tab, inviting you to sign up' },
  ],
  [
    { src: 'home', caption: 'Every place, one app', tone: 'navy', alt: 'The home screen listing sample places with items waiting' },
    { src: 'scan', caption: 'Scan the poster', tone: 'night', alt: 'The scan screen, ready to read a poster’s QR code' },
    { src: 'scarf', caption: 'Say it’s yours', tone: 'pink', alt: 'A sample red wool scarf with a This is mine button' },
  ],
  [
    { src: 'box', caption: 'The whole box, in photos', tone: 'pink', alt: 'A sample library’s lost property box: glasses, a tote, keys and a scarf' },
    { src: 'signup', caption: 'Sign up in seconds', tone: 'cyan', alt: 'The sign up screen with Google, Microsoft and email' },
    { src: 'code', caption: 'No camera? Type the code', tone: 'mist', alt: 'The screen for typing a box code by hand' },
  ],
  [
    { src: 'search', caption: 'Search by place', tone: 'mist', alt: 'Search, listing seven sample places' },
    { src: 'rucksack', caption: 'Where and when', tone: 'navy', alt: 'A sample green rucksack with where and when it was found' },
    { src: 'box2', caption: 'Photos, not lists', tone: 'night', alt: 'A sample leisure centre’s box with a key, a bottle and a beanie' },
  ],
];

function Card({ shot, hidden, priority }: { shot: Shot; hidden?: boolean; priority?: boolean }) {
  return (
    <figure className={`shot shot--${shot.tone}`}>
      <figcaption className="shot__caption">{shot.caption}</figcaption>
      <div className="shot__phone">
        <Image
          src={`/screens/store/${shot.src}.webp`}
          alt={hidden ? '' : shot.alt}
          width={600}
          height={1301}
          priority={priority}
          sizes="(max-width: 760px) 44vw, 250px"
        />
      </div>
    </figure>
  );
}

export function StoreWall() {
  return (
    <div className="wall">
      {COLUMNS.map((column, c) => (
        <div key={c} className={`wall__col wall__col--${c + 1}`}>
          <div className="wall__track">
            {column.map((shot, i) => (
              <Card key={shot.src} shot={shot} priority={i === 0} />
            ))}
            {/* A second copy so the drift loops without a gap. Screen readers skip it. */}
            <div className="wall__copy" aria-hidden="true">
              {column.map((shot) => (
                <Card key={shot.src} shot={shot} hidden />
              ))}
            </div>
          </div>
        </div>
      ))}
    </div>
  );
}
