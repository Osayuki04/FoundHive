// Lesson 15: one found item in a list. Used by the public box and by staff.

import type { ReactNode } from 'react';
import { Image, Pressable, Text, View } from 'react-native';
import type { PublicItem } from '@/api/types';
import { formatDate, nice } from '@/lib/format';
import { radius, space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';
import { Icon } from './Icon';

type Props = {
  item: Pick<PublicItem, 'name' | 'category' | 'description' | 'dateFound' | 'building' | 'photoUrl'>;
  onPress?: () => void;
  /** Extra line underneath, like the status for staff. */
  footer?: ReactNode;
};

export function ItemCard({ item, onPress, footer }: Props) {
  const s = useStyles();
  const c = useColours();
  const meta = [nice(item.category), `Found ${formatDate(item.dateFound)}`, item.building].filter(Boolean).join(' · ');
  return (
    <Pressable
      accessibilityRole={onPress ? 'button' : undefined}
      accessibilityLabel={`${item.name}. ${meta}`}
      onPress={onPress}
      disabled={!onPress}
      style={({ pressed }) => [s.card, pressed && s.pressed]}
    >
      {item.photoUrl ? (
        <Image source={{ uri: item.photoUrl }} style={s.photo} accessibilityIgnoresInvertColors />
      ) : (
        <View style={[s.photo, s.noPhoto]}>
          <Icon name={item.category} size={26} color={c.accent} />
        </View>
      )}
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
        {footer}
      </View>
      {onPress ? <Icon name="chevron" size={14} color={c.textSecondary} /> : null}
    </Pressable>
  );
}

const useStyles = makeStyles((c) => ({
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
  pressed: { opacity: 0.6 },
  photo: { width: 64, height: 64, borderRadius: radius.sm },
  noPhoto: { backgroundColor: c.accentSoft, alignItems: 'center', justifyContent: 'center' },
  words: { flex: 1, gap: 2 },
  name: { ...type.headline, color: c.text },
  meta: { ...type.footnote, color: c.textSecondary },
  description: { ...type.subhead, color: c.text, marginTop: 2 },
}));
