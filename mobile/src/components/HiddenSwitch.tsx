// "Keep off the public list": for wallets, bank cards, IDs and phones. The item stays in the box and
// in matching, but strangers can't browse it; the owner describes it instead. Documents always are.

import { Switch, Text, View } from 'react-native';
import { space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

export function HiddenSwitch({ value, onChange, locked, disabled }: { value: boolean; onChange: (hidden: boolean) => void; locked?: boolean; disabled?: boolean }) {
  const s = useStyles();
  const c = useColours();
  return (
    <View style={s.row}>
      <View style={s.words}>
        <Text style={s.title}>Keep off the public list</Text>
        <Text style={s.body}>{locked ? 'Documents are always private.' : 'For wallets, cards, IDs and phones.'}</Text>
      </View>
      <Switch
        accessibilityLabel="Keep off the public list"
        value={locked || value}
        onValueChange={onChange}
        disabled={locked || disabled}
        trackColor={{ true: c.primary, false: c.border }}
      />
    </View>
  );
}

const useStyles = makeStyles((c) => ({
  row: { flexDirection: 'row', alignItems: 'center', gap: space.md },
  words: { flex: 1, gap: 2 },
  title: { ...type.headline, color: c.text },
  body: { ...type.footnote, color: c.textSecondary },
}));
