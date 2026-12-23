// The pickup ticket: a pink header with the item, a perforated tear line, and the code underneath
// in big letters. The desk types the code; the person shows photo ID.

import { Text, View } from 'react-native';
import Animated, { FadeIn, ReduceMotion } from 'react-native-reanimated';
import { brand, radius, space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

type Props = {
  itemName: string;
  place: string;
  code: string;
  collectBy?: string;
};

export function Ticket({ itemName, place, code, collectBy }: Props) {
  const s = useStyles();
  const c = useColours();
  return (
    <Animated.View entering={FadeIn.duration(260).reduceMotion(ReduceMotion.System)} style={s.ticket}>
      <View style={s.top}>
        <Text style={s.eyebrow}>PICKUP TICKET</Text>
        <Text style={s.item} numberOfLines={2}>
          {itemName}
        </Text>
        <Text style={s.place}>{place}</Text>
      </View>
      <View style={s.tear} accessibilityElementsHidden importantForAccessibility="no-hide-descendants">
        <View style={[s.notch, s.notchLeft, { backgroundColor: c.grouped }]} />
        <View style={s.dashes}>
          {Array.from({ length: 18 }, (_, i) => (
            <View key={i} style={s.dash} />
          ))}
        </View>
        <View style={[s.notch, s.notchRight, { backgroundColor: c.grouped }]} />
      </View>
      <View style={s.bottom} accessible accessibilityLabel={`Pickup code ${code.split('').join(' ')}`}>
        <Text style={s.label}>Show this code at the desk</Text>
        <Text style={s.code} selectable adjustsFontSizeToFit numberOfLines={1}>
          {code}
        </Text>
        {collectBy ? <Text style={s.by}>Collect by {collectBy} · Bring photo ID</Text> : <Text style={s.by}>Bring photo ID</Text>}
      </View>
    </Animated.View>
  );
}

const useStyles = makeStyles((c) => ({
  ticket: { borderRadius: radius.tile, overflow: 'hidden', backgroundColor: c.card, borderWidth: 1, borderColor: c.border },
  top: { backgroundColor: brand.pink, padding: space.xl, gap: space.xs },
  eyebrow: { ...type.eyebrow, color: brand.onPink, opacity: 0.75 },
  item: { ...type.title2, color: brand.onPink },
  place: { ...type.subhead, color: brand.onPink },
  tear: { height: 24, justifyContent: 'center' },
  notch: { position: 'absolute', width: 24, height: 24, borderRadius: 12, top: 0 },
  notchLeft: { left: -12 },
  notchRight: { right: -12 },
  dashes: { flexDirection: 'row', justifyContent: 'space-between', marginHorizontal: space.xl },
  dash: { width: 8, height: 2, borderRadius: 1, backgroundColor: c.border },
  bottom: { alignItems: 'center', paddingHorizontal: space.xl, paddingBottom: space.xl, paddingTop: space.sm, gap: space.sm },
  label: { ...type.footnote, color: c.textSecondary },
  code: { ...type.code, color: c.text },
  by: { ...type.footnote, color: c.textSecondary, textAlign: 'center' },
}));
