// Fills a FoundHive server with sample places and found items, with photos, through the public API.
// Safe to run twice: a place that already has items is left alone.
//
//   node scripts/seed/seed-demo.mjs                      # http://localhost:8080, Mailpit on :8025
//   API=http://localhost:8095 node scripts/seed/seed-demo.mjs
//
// Each place is signed up like a real one; the owner's "confirm your email" link is read from Mailpit,
// so this only works where the server sends mail to Mailpit (development). All names are made up.

import { readFile } from 'node:fs/promises';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const API = process.env.API ?? 'http://localhost:8080';
const MAILPIT = process.env.MAILPIT ?? 'http://localhost:8025';
const PASSWORD = process.env.SEED_PASSWORD ?? 'sample-desk-password';
const PRIVATE_PHOTOS = new Set(['ELECTRONICS', 'DOCUMENT', 'JEWELLERY']);
const photos = join(dirname(fileURLToPath(import.meta.url)), 'photos');

const daysAgo = (n) => {
  const d = new Date();
  d.setDate(d.getDate() - n);
  return d.toISOString().slice(0, 10);
};

// [category, name, description, photo, days ago, building, extras]
const places = [
  {
    name: 'Northgate Leisure Centre',
    slug: 'northgate-leisure',
    items: [
      ['KEYS', 'Locker key, orange tag', 'Single key on a round orange tag.', 'locker-key', 1, 'Changing rooms', { numberOfKeys: 1, hasKeyring: true }],
      ['ACCESSORY', 'Blue water bottle', 'Light blue metal bottle with a loop lid.', 'bottle', 2, 'Gym floor', { accessoryType: 'Bottle', colour: 'Blue' }],
      ['CLOTHING', 'Grey beanie', 'Ribbed wool hat.', 'beanie', 3, 'Reception', { colour: 'Grey' }],
      ['ELECTRONICS', 'White earbuds', 'Wireless earbuds in a white case.', 'earbuds', 4, 'Studio 2', {}],
      ['BAG', 'Green rucksack', 'Canvas rucksack with two side pockets.', 'rucksack', 6, 'Pool viewing area', { colour: 'Green' }],
      ['CLOTHING', 'Navy hoodie', 'Plain navy hoodie.', 'hoodie', 9, 'Sports hall', { colour: 'Navy' }],
    ],
  },
  {
    name: 'Harbour View Hotel',
    slug: 'harbour-view-hotel',
    items: [
      ['ELECTRONICS', 'Laptop charger', 'White charger with a USB-C cable.', 'charger', 1, 'Business lounge', {}],
      ['JEWELLERY', 'Silver bracelet', 'Thin chain bracelet.', 'bracelet', 2, 'Room 4 floor', { material: 'Silver' }],
      ['ACCESSORY', 'Round glasses', 'Tortoiseshell frames.', 'glasses', 3, 'Restaurant', { accessoryType: 'Glasses' }],
      ['BAG', 'Brown leather tote', 'Tan leather tote bag.', 'tote', 5, 'Lobby', { colour: 'Brown' }],
      ['ACCESSORY', 'Black umbrella', 'Compact folding umbrella.', 'umbrella', 7, 'Entrance', { accessoryType: 'Umbrella', colour: 'Black' }],
      ['OTHER', 'Brown wallet', 'Small leather wallet.', 'wallet', 8, 'Bar', { kind: 'Wallet' }],
      ['CLOTHING', 'Red wool scarf', 'Fringed red scarf.', 'scarf', 11, 'Cloakroom', { colour: 'Red' }],
    ],
  },
  {
    name: 'Central Station Lost Property',
    slug: 'central-station',
    items: [
      ['ELECTRONICS', 'Black phone', 'Black phone in a plain case.', 'phone', 0, 'Platform 3', {}],
      ['KEYS', 'Car keys with blue fob', 'Car key and house key on a ring.', 'car-keys', 1, 'Ticket hall', { numberOfKeys: 2, hasKeyring: true }],
      ['ACCESSORY', 'Black umbrella', 'Folding umbrella with a strap.', 'umbrella', 2, 'Platform 1', { accessoryType: 'Umbrella', colour: 'Black' }],
      ['BAG', 'Green rucksack', 'Canvas rucksack.', 'rucksack', 3, 'Waiting room', { colour: 'Green' }],
      ['DOCUMENT', 'ID card on lanyard', 'Card on a blue lanyard.', 'id-card', 4, 'Concourse', { documentType: 'ID card' }],
      ['CLOTHING', 'Grey beanie', 'Wool hat.', 'beanie', 6, 'Platform 5', { colour: 'Grey' }],
      ['OTHER', 'Brown wallet', 'Leather wallet.', 'wallet', 9, 'Café', { kind: 'Wallet' }],
      ['ELECTRONICS', 'White earbuds', 'Earbuds in a case.', 'earbuds', 12, 'Platform 2', {}],
    ],
  },
  {
    name: 'Westfield Arena',
    slug: 'westfield-arena',
    items: [
      ['CLOTHING', 'Navy hoodie', 'Navy hoodie, size M.', 'hoodie', 1, 'Block C', { colour: 'Navy', size: 'M' }],
      ['ELECTRONICS', 'Black phone', 'Phone in a black case.', 'phone', 1, 'Row 14', {}],
      ['ACCESSORY', 'Blue water bottle', 'Metal bottle.', 'bottle', 2, 'Gate 4', { accessoryType: 'Bottle', colour: 'Blue' }],
      ['JEWELLERY', 'Silver bracelet', 'Chain bracelet.', 'bracelet', 4, 'Standing area', { material: 'Silver' }],
      ['CLOTHING', 'Red wool scarf', 'Red scarf with fringe.', 'scarf', 8, 'Block A', { colour: 'Red' }],
    ],
  },
  {
    name: 'St Aldric’s College',
    slug: 'st-aldrics-college',
    items: [
      ['DOCUMENT', 'Student ID card', 'Card on a blue lanyard.', 'id-card', 0, 'Library', { documentType: 'Student ID' }],
      ['ELECTRONICS', 'Laptop charger', 'USB-C charger.', 'charger', 2, 'Room B12', {}],
      ['ACCESSORY', 'Round glasses', 'Tortoiseshell glasses.', 'glasses', 3, 'Canteen', { accessoryType: 'Glasses' }],
      ['BAG', 'Green rucksack', 'Rucksack with buckles.', 'rucksack', 5, 'Sports hall', { colour: 'Green' }],
      ['KEYS', 'Locker key', 'Key with an orange tag.', 'locker-key', 7, 'Main corridor', { numberOfKeys: 1, hasKeyring: true }],
      ['CLOTHING', 'Grey beanie', 'Wool hat.', 'beanie', 10, 'Bus stop', { colour: 'Grey' }],
    ],
  },
  {
    name: 'Eastbrook Public Library',
    slug: 'eastbrook-library',
    items: [
      ['ACCESSORY', 'Round glasses', 'Glasses left on a desk.', 'glasses', 1, 'Reading room', { accessoryType: 'Glasses' }],
      ['BAG', 'Brown leather tote', 'Leather tote.', 'tote', 2, 'Children’s floor', { colour: 'Brown' }],
      ['KEYS', 'Car keys with blue fob', 'Two keys on a ring.', 'car-keys', 4, 'Front desk', { numberOfKeys: 2, hasKeyring: true }],
      ['CLOTHING', 'Red wool scarf', 'Red scarf.', 'scarf', 6, 'Quiet study', { colour: 'Red' }],
      ['ELECTRONICS', 'White earbuds', 'Earbuds in a white case.', 'earbuds', 9, 'Computer area', {}],
    ],
  },
];

async function call(path, { method = 'GET', body, token, form } = {}) {
  const res = await fetch(`${API}${path}`, {
    method,
    headers: {
      ...(body ? { 'Content-Type': 'application/json' } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: form ?? (body ? JSON.stringify(body) : undefined),
  });
  const text = await res.text();
  const data = text ? JSON.parse(text) : null;
  return { status: res.status, data };
}

/** The newest email to this address, from Mailpit, and the verify-email token in it. */
async function verificationToken(email) {
  for (let attempt = 0; attempt < 20; attempt++) {
    const search = await fetch(`${MAILPIT}/api/v1/search?query=${encodeURIComponent(`to:"${email}"`)}`).then((r) => r.json());
    const newest = search.messages?.[0];
    if (newest) {
      const message = await fetch(`${MAILPIT}/api/v1/message/${newest.ID}`).then((r) => r.json());
      const match = `${message.Text} ${message.HTML}`.match(/token=([A-Za-z0-9_\-.%]+)/);
      if (match) return decodeURIComponent(match[1]);
    }
    await new Promise((r) => setTimeout(r, 500));
  }
  throw new Error(`No verification email for ${email} in Mailpit`);
}

for (const place of places) {
  const email = `desk@${place.slug}.example`;
  // Already signed up on an earlier run? Then just log in.
  let login = await call('/api/v1/auth/login', { method: 'POST', body: { email, password: PASSWORD } });
  if (login.status === 429) {
    console.log(`${place.name}: login rate limit hit, run again later`);
    continue;
  }
  if (login.status !== 200) {
    const signup = await call('/api/v1/signup', {
      method: 'POST',
      body: { institutionName: place.name, slug: place.slug, yourName: 'Sample Desk', email, password: PASSWORD },
    });
    if (signup.status === 429) {
      // The server allows a few sign-ups per address per hour. Run the script again later for the rest.
      console.log(`${place.name}: sign-up rate limit hit, run again later`);
      continue;
    }
    if (signup.status !== 201) {
      throw new Error(`Sign-up failed for ${place.slug} (${signup.status}): ${JSON.stringify(signup.data)}`);
    }
    const verifyToken = await verificationToken(email);
    const verified = await call(`/api/v1/auth/verify-email?token=${encodeURIComponent(verifyToken)}`);
    if (verified.status !== 200) throw new Error(`Verify failed for ${place.slug}: ${JSON.stringify(verified.data)}`);
    login = await call('/api/v1/auth/login', { method: 'POST', body: { email, password: PASSWORD } });
  }
  if (login.status !== 200) throw new Error(`Login failed for ${place.slug}: ${JSON.stringify(login.data)}`);
  const token = login.data.accessToken;

  const existing = await call(`/api/v1/institutions/${place.slug}/items?size=1`, { token });
  if ((existing.data?.totalElements ?? 0) > 0) {
    console.log(`${place.name}: already has items, skipped`);
    continue;
  }

  for (const [category, name, description, photo, ago, building, extras] of place.items) {
    const created = await call(`/api/v1/institutions/${place.slug}/items`, {
      method: 'POST',
      token,
      body: { category, name, description, dateFound: daysAgo(ago), building, ...extras },
    });
    if (created.status !== 201) throw new Error(`Item failed (${name}): ${JSON.stringify(created.data)}`);
    const form = new FormData();
    form.append('photo', new Blob([await readFile(join(photos, `${photo}.jpg`))], { type: 'image/jpeg' }), `${photo}.jpg`);
    const uploaded = await call(`/api/v1/institutions/${place.slug}/items/${created.data.id}/photo`, { method: 'POST', token, form });
    if (uploaded.status !== 200) throw new Error(`Photo failed (${name}): ${JSON.stringify(uploaded.data)}`);
    // Phones, documents and jewellery keep their photo private (only the owner should describe them).
    if (!PRIVATE_PHOTOS.has(category)) {
      const shown = await call(`/api/v1/institutions/${place.slug}/items/${created.data.id}`, {
        method: 'PATCH',
        token,
        body: { version: uploaded.data.version, photoPublic: true },
      });
      if (shown.status !== 200) throw new Error(`Publishing photo failed (${name}): ${JSON.stringify(shown.data)}`);
    }
  }
  console.log(`${place.name}: ${place.items.length} items`);
}
