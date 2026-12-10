import { Backpack, FileText, Gem, Headphones, KeyRound, Package, Shirt, Umbrella } from 'lucide-react';
import type { Category } from '@/lib/sample';

const ICONS = {
  Electronics: Headphones,
  Clothing: Shirt,
  Document: FileText,
  Bag: Backpack,
  Accessory: Umbrella,
  Jewellery: Gem,
  Keys: KeyRound,
  Other: Package,
} satisfies Record<Category, unknown>;

export function CategoryIcon({ category, size = 20 }: { category: Category; size?: number }) {
  const Icon = ICONS[category];
  return <Icon size={size} strokeWidth={2} aria-hidden="true" />;
}
