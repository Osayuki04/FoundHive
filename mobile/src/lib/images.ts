// The app's own photographs. The place photos and the flat-lay are the website's
// (website/public/images); poster, desk and shelf were generated for the app. See
// mobile/assets/images/CREDITS.md.

/** A photo bundled with the app: what require() gives for an image file. */
export type AppImage = number;

export const images = {
  flatlay: require('../../assets/images/flatlay.webp'),
  poster: require('../../assets/images/poster.webp'),
  desk: require('../../assets/images/desk.webp'),
  shelf: require('../../assets/images/shelf.webp'),
} satisfies Record<string, AppImage>;

const places = {
  library: require('../../assets/images/places/library.webp'),
  gym: require('../../assets/images/places/gym.webp'),
  hotel: require('../../assets/images/places/hotel.webp'),
  school: require('../../assets/images/places/school.webp'),
  stadium: require('../../assets/images/places/stadium.webp'),
  station: require('../../assets/images/places/station.webp'),
} satisfies Record<string, AppImage>;

type Place = keyof typeof places;

// Words in an institution's name that say what kind of place it is.
const clues: [RegExp, Place][] = [
  [/librar|archive|reading/i, 'library'],
  [/gym|fitness|leisure|sport|pool|club/i, 'gym'],
  [/hotel|inn|resort|hostel|suites/i, 'hotel'],
  [/school|college|academy|universit|campus/i, 'school'],
  [/stadium|arena|venue|theatre|theater|hall|centre|center|park/i, 'stadium'],
  [/station|airport|rail|transit|transport|bus|metro/i, 'station'],
];

const order: Place[] = ['library', 'gym', 'hotel', 'school', 'stadium', 'station'];

/** A photo that suits a place, from its name. Unknown names always get the same photo. */
export function placePhoto(name: string): AppImage {
  const match = clues.find(([clue]) => clue.test(name));
  if (match) {
    return places[match[1]];
  }
  let hash = 0;
  for (const ch of name) {
    hash = (hash * 31 + ch.charCodeAt(0)) | 0;
  }
  return places[order[Math.abs(hash) % order.length]];
}

// Electronics, jewellery and documents never show their real photo to the public: it would show a
// liar what to describe, or someone's personal data. They get a stand-in of that kind of thing instead,
// always labelled as not the real photo.
const standIns = {
  phone: require('../../assets/images/standins/phone.webp'),
  charger: require('../../assets/images/standins/charger.webp'),
  earbuds: require('../../assets/images/standins/earbuds.webp'),
  bracelet: require('../../assets/images/standins/bracelet.webp'),
  idCard: require('../../assets/images/standins/id-card.webp'),
} satisfies Record<string, AppImage>;

type StandIn = keyof typeof standIns;

// The stand-ins each private category may use; the first is its default.
const privateCategories: Record<string, StandIn[]> = {
  ELECTRONICS: ['phone', 'charger', 'earbuds'],
  JEWELLERY: ['bracelet'],
  DOCUMENT: ['idCard'],
};

const standInClues: [RegExp, StandIn][] = [
  [/charger|cable|adapter|plug/i, 'charger'],
  [/earbud|airpod|headphone|earphone/i, 'earbuds'],
  [/bracelet|ring|necklace|watch|earring|bangle|chain/i, 'bracelet'],
  [/\bid\b|card|passport|licen[cs]e|badge/i, 'idCard'],
  [/phone|tablet|ipad|laptop|kindle/i, 'phone'],
];

/** A stand-in picture for an item whose real photo stays private, or null if its kind can be shown. */
export function standInFor(item: { category: string; name: string }): AppImage | null {
  const allowed = privateCategories[String(item.category).toUpperCase()];
  if (!allowed) {
    return null;
  }
  const match = standInClues.find(([clue, standIn]) => allowed.includes(standIn) && clue.test(item.name));
  return standIns[match ? match[1] : allowed[0]];
}
