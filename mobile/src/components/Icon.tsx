// Icons: SF Symbols on iPhone, Material Symbols on Android, through expo-symbols.
// Screens ask for an icon by what it means ("search"), and this file picks the right picture.

import { SymbolView } from 'expo-symbols';
import type { ComponentProps } from 'react';

type SymbolName = ComponentProps<typeof SymbolView>['name'];

const icons = {
  home: { ios: 'house.fill', android: 'home' },
  search: { ios: 'magnifyingglass', android: 'search' },
  scan: { ios: 'qrcode.viewfinder', android: 'qr_code_scanner' },
  activity: { ios: 'tray.full.fill', android: 'inventory_2' },
  account: { ios: 'person.crop.circle.fill', android: 'person' },
  chevron: { ios: 'chevron.right', android: 'chevron_right' },
  building: { ios: 'building.2.fill', android: 'apartment' },
  keyboard: { ios: 'keyboard', android: 'keyboard' },
  bell: { ios: 'bell.fill', android: 'notifications' },
  location: { ios: 'mappin.and.ellipse', android: 'location_on' },
  calendar: { ios: 'calendar', android: 'calendar_today' },
  close: { ios: 'xmark', android: 'close' },
  check: { ios: 'checkmark.circle.fill', android: 'check_circle' },
  history: { ios: 'clock.arrow.circlepath', android: 'history' },
  signOut: { ios: 'rectangle.portrait.and.arrow.right', android: 'logout' },
  trash: { ios: 'trash', android: 'delete' },
  download: { ios: 'square.and.arrow.down', android: 'download' },
  staff: { ios: 'person.badge.key.fill', android: 'badge' },
  add: { ios: 'plus', android: 'add' },
  camera: { ios: 'camera.fill', android: 'photo_camera' },
  photo: { ios: 'photo', android: 'image' },
  help: { ios: 'questionmark.circle', android: 'help' },
  info: { ios: 'info.circle', android: 'info' },
  arrow: { ios: 'arrow.right', android: 'arrow_forward' },
  lock: { ios: 'lock.fill', android: 'lock' },
  mail: { ios: 'envelope.fill', android: 'mail' },
  claims: { ios: 'checklist', android: 'fact_check' },
  handover: { ios: 'hand.raised.fill', android: 'front_hand' },
  error: { ios: 'exclamationmark.triangle.fill', android: 'error' },
  eye: { ios: 'eye', android: 'visibility' },
  eyeOff: { ios: 'eye.slash', android: 'visibility_off' },
  // Item categories
  ELECTRONICS: { ios: 'iphone', android: 'devices' },
  CLOTHING: { ios: 'tshirt.fill', android: 'checkroom' },
  DOCUMENT: { ios: 'doc.text.fill', android: 'description' },
  BAG: { ios: 'bag.fill', android: 'backpack' },
  ACCESSORY: { ios: 'eyeglasses', android: 'watch' },
  JEWELLERY: { ios: 'sparkles', android: 'diamond' },
  KEYS: { ios: 'key.fill', android: 'key' },
  OTHER: { ios: 'shippingbox.fill', android: 'category' },
} satisfies Record<string, { ios: string; android: string }>;

export type IconName = keyof typeof icons;

type Props = { name: IconName; size?: number; color: string };

/** Decorative by default: screen readers skip it, so put the meaning in a label next to it. */
export function Icon({ name, size = 22, color }: Props) {
  const { ios, android } = icons[name];
  return (
    <SymbolView
      name={{ ios, android, web: android } as SymbolName}
      size={size}
      tintColor={color}
      accessibilityElementsHidden
      importantForAccessibility="no"
    />
  );
}
