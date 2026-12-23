// One found item. ItemTile is the square photo card in the public box's two-column grid;
// ItemCard is the wider row staff use, with room for a status underneath.

import type { ReactNode } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { Image } from 'expo-image';
import type { PublicItem } from '@/api/types';
import { formatDate, nice } from '@/lib/format';
import { standInFor } from '@/lib/images';
import { radius, space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';
import { Icon } from './Icon';
import { PressableScale } from './ui';

type ItemLike = Pick<PublicItem, 'name' | 'category' | 'description' | 'dateFound' | 'building' | 'photoUrl'>;

/**
 * The photo. When the public may not see it (electronics, jewellery, documents), a stand-in picture of
 * that kind of thing with a lock and, on big photos, "Real photo kept private". Otherwise, with no photo,
 * the category's icon.
 */
export function ItemPhoto({ item, size, style }: { item: Pick<ItemLike, 'photoUrl' | 'category' | 'name'>; size: number; style?: object }) {
  const s = useStyles();
  const c = useColours();
  if (item.photoUrl) {
    return (
      <Image
        source={{ uri: item.photoUrl }}
        style={[s.photo, style]}
        contentFit="cover"
        transition={180}
        accessibilityLabel={`Photo of ${item.name}`}
      />
    );
  }
  const standIn = standInFor(item);
  if (standIn) {
    const big = size >= 72;
    return (
      <View style={[s.photo, style, s.clip]} accessible accessibilityLabel={`${item.name}. Not the real photo: it is kept private`}>
        <Image source={standIn} style={s.fill} contentFit="cover" transition={180} />
        <View style={[s.private, big ? s.privateBig : s.privateSmall]}>
          <Icon name="lock" size={big ? 13 : 11} color="#0A1630" />
          {big ? <Text style={s.privateText}>Real photo kept private</Text> : null}
        </View>
      </View>
    );
  }
  return (
    <View style={[s.photo, s.noPhoto, style]}>
      <Icon name={item.category} size={size} color={c.selected} />
    </View>
  );
}

/** A tall rounded photo with a small round category badge, then the name and the day it was found
 * (after Tabby's product grid). */
export function ItemTile({ item, onPress }: { item: ItemLike; onPress: () => void }) {
  const s = useStyles();
  const c = useColours();
  return (
    <PressableScale accessibilityLabel={`${item.name}. Found ${formatDate(item.dateFound)}`} onPress={onPress} style={s.tile}>
      <View>
        <ItemPhoto item={item} size={40} style={s.tilePhoto} />
        {item.photoUrl ? (
          <View style={s.tileBadge}>
            <Icon name={item.category} size={15} color={c.text} />
          </View>
        ) : null}
      </View>
      <Text style={s.tileName} numberOfLines={1}>
        {item.name}
      </Text>
      <Text style={s.tileDate}>{shortDate(item.dateFound)}</Text>
    </PressableScale>
  );
}

/** "2026-12-02" becomes "2 Dec". */
function shortDate(iso: string): string {
  return formatDate(iso).replace(/ \d{4}$/, '');
}

type Props = {
  item: ItemLike;
  onPress?: () => void;
  /** Extra line underneath, like the status for staff. */
  footer?: ReactNode;
};

/** A row with a thumbnail, for staff lists. */
export function ItemCard({ item, onPress, footer }: Props) {
  const s = useStyles();
  const c = useColours();
  const meta = [nice(item.category), `Found ${formatDate(item.dateFound)}`, item.building].filter(Boolean).join(' · ');
  return (
    <PressableScale
      accessibilityLabel={`${item.name}. ${meta}`}
      onPress={onPress}
      disabled={!onPress}
      scaleTo={0.985}
      style={s.card}
    >
      <ItemPhoto item={item} size={24} style={s.thumb} />
      <View style={s.words}>
        <Text style={s.name} numberOfLines={1}>
          {item.name}
        </Text>
        <Text style={s.meta} numberOfLines={1}>
          {meta}
        </Text>
        {item.description ? (
          <Text style={s.description} numberOfLines={2}>
            {item.description}
          </Text>
        ) : null}
        {footer ? <View style={s.footer}>{footer}</View> : null}
      </View>
      {onPress ? <Icon name="chevron" size={13} color={c.textTertiary} /> : null}
    </PressableScale>
  );
}

const useStyles = makeStyles((c) => ({
  photo: { backgroundColor: c.field },
  noPhoto: { alignItems: 'center', justifyContent: 'center' },
  clip: { overflow: 'hidden' },
  fill: StyleSheet.absoluteFill,
  private: {
    position: 'absolute',
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
    backgroundColor: 'rgba(255, 255, 255, 0.92)',
    borderRadius: radius.full,
  },
  privateSmall: { left: space.sm, bottom: space.sm, width: 26, height: 26, justifyContent: 'center' },
  privateBig: { left: space.lg, bottom: space.xxl + space.lg, paddingHorizontal: space.md, paddingVertical: 6 },
  privateText: { ...type.caption, fontFamily: type.headline.fontFamily, color: '#0A1630' },

  tile: { flex: 1, gap: 2 },
  tilePhoto: { width: '100%', aspectRatio: 0.86, borderRadius: radius.md },
  tileBadge: {
    position: 'absolute',
    right: space.sm,
    bottom: space.sm,
    width: 32,
    height: 32,
    borderRadius: 16,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: c.card,
  },
  tileName: { ...type.subhead, color: c.textSecondary, marginTop: space.sm },
  tileDate: { ...type.headline, fontSize: 15, color: c.text },

  card: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: space.md,
    padding: space.md,
    borderRadius: radius.md,
    backgroundColor: c.card,
    borderWidth: 1,
    borderColor: c.border,
  },
  thumb: { width: 68, height: 68, borderRadius: radius.card },
  words: { flex: 1, gap: 2 },
  name: { ...type.headline, color: c.text },
  meta: { ...type.footnote, color: c.textSecondary },
  description: { ...type.subhead, color: c.text, marginTop: 2 },
  footer: { marginTop: space.xs },
}));
