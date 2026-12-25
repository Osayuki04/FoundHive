// Questions only the real owner can answer well, by category. The public listing never shows these
// details, so a stranger can't read them off the item. The answers go to staff with the claim.

import type { Category } from '@/api/types';

export type ClaimQuestion = { ask: string; placeholder: string };

export const CLAIM_QUESTIONS: Record<Category, [ClaimQuestion, ClaimQuestion]> = {
  ELECTRONICS: [
    { ask: 'What’s on the lock screen?', placeholder: 'A photo of my dog' },
    { ask: 'Case, stickers or marks?', placeholder: 'Clear case, crack in one corner' },
  ],
  CLOTHING: [
    { ask: 'Size and brand?', placeholder: 'Medium, Uniqlo' },
    { ask: 'Anything in the pockets?', placeholder: 'A receipt and a hair tie' },
  ],
  DOCUMENT: [
    { ask: 'The name on it, as written?', placeholder: 'Exactly as printed' },
    { ask: 'Anything with it?', placeholder: 'In a blue cover' },
  ],
  BAG: [
    { ask: 'What’s inside?', placeholder: 'Laptop charger, notebook, water bottle' },
    { ask: 'Tags, keyrings or marks?', placeholder: 'Pink keyring on the zip' },
  ],
  ACCESSORY: [
    { ask: 'Brand or make?', placeholder: 'Ray-Ban' },
    { ask: 'Marks or engraving?', placeholder: 'Scratch on the left lens' },
  ],
  JEWELLERY: [
    { ask: 'Metal and stones?', placeholder: 'Silver, one small blue stone' },
    { ask: 'Any engraving?', placeholder: 'Initials inside the band' },
  ],
  KEYS: [
    { ask: 'How many keys, and what for?', placeholder: 'Three: house, bike, locker' },
    { ask: 'What’s on the keyring?', placeholder: 'A small rubber duck' },
  ],
  OTHER: [
    { ask: 'What makes it yours?', placeholder: 'My name on a label' },
    { ask: 'Any marks or labels?', placeholder: 'Sticker on the bottom' },
  ],
};

/** The claim's description: the answers as "question: answer" lines, then anything else they wrote. */
export function claimDescription(category: Category | undefined, answers: string[], extra: string): string {
  const lines = category
    ? CLAIM_QUESTIONS[category].map((q, i) => (answers[i]?.trim() ? `${q.ask} ${answers[i].trim()}` : '')).filter(Boolean)
    : [];
  if (extra.trim()) lines.push(extra.trim());
  return lines.join('\n');
}
