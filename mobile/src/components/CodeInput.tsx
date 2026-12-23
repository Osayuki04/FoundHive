// A code typed into a row of boxes: the 6-digit email code, or the 8-character pickup code.
// One real TextInput sits invisibly on top, so paste, autofill and screen readers all still work.

import { useRef, useState, type ComponentRef } from 'react';
import { Pressable, Text, TextInput, View, type KeyboardTypeOptions } from 'react-native';
import Animated, { ReduceMotion, ZoomIn } from 'react-native-reanimated';
import { radius, space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

type Props = {
  label: string;
  value: string;
  onChange: (value: string) => void;
  length: number;
  keyboardType?: KeyboardTypeOptions;
  /** Email codes are digits only; pickup codes keep capitals. */
  digitsOnly?: boolean;
  autoFocus?: boolean;
  error?: string;
  oneTimeCode?: boolean;
  onFilled?: (value: string) => void;
};

export function CodeInput({ label, value, onChange, length, keyboardType = 'default', digitsOnly, autoFocus, error, oneTimeCode, onFilled }: Props) {
  const s = useStyles();
  const c = useColours();
  const input = useRef<ComponentRef<typeof TextInput>>(null);
  const [focused, setFocused] = useState(false);
  const cells = Array.from({ length }, (_, i) => value[i] ?? '');
  const current = Math.min(value.length, length - 1);

  function change(text: string) {
    const clean = (digitsOnly ? text.replace(/\D/g, '') : text.replace(/\s/g, '')).slice(0, length);
    onChange(clean);
    if (clean.length === length) {
      onFilled?.(clean);
    }
  }

  return (
    <View style={s.wrap}>
      <Text style={s.label}>{label}</Text>
      <Pressable onPress={() => input.current?.focus()} style={s.row} accessible={false}>
        {cells.map((char, i) => (
          <View
            key={i}
            style={[
              s.cell,
              length > 6 && s.cellNarrow,
              focused && i === current && s.cellActive,
              error ? s.cellError : null,
            ]}
          >
            {char ? (
              <Animated.Text entering={ZoomIn.duration(140).reduceMotion(ReduceMotion.System)} style={s.char}>
                {char}
              </Animated.Text>
            ) : null}
          </View>
        ))}
        <TextInput
          ref={input}
          accessibilityLabel={label}
          value={value}
          onChangeText={change}
          onFocus={() => setFocused(true)}
          onBlur={() => setFocused(false)}
          keyboardType={keyboardType}
          autoCapitalize="none"
          autoCorrect={false}
          autoFocus={autoFocus}
          maxLength={length}
          autoComplete={oneTimeCode ? 'one-time-code' : 'off'}
          textContentType={oneTimeCode ? 'oneTimeCode' : 'none'}
          caretHidden
          selectionColor={c.accent}
          style={s.hidden}
        />
      </Pressable>
      {error ? (
        <Text style={s.error} accessibilityLiveRegion="polite">
          {error}
        </Text>
      ) : null}
    </View>
  );
}

const useStyles = makeStyles((c) => ({
  wrap: { gap: space.sm },
  label: { ...type.subhead, fontFamily: type.headline.fontFamily, color: c.text },
  row: { flexDirection: 'row', gap: space.sm },
  cell: {
    flex: 1,
    aspectRatio: 0.82,
    maxHeight: 64,
    borderRadius: radius.card,
    backgroundColor: c.field,
    borderWidth: 1.5,
    borderColor: 'transparent',
    alignItems: 'center',
    justifyContent: 'center',
  },
  cellNarrow: { aspectRatio: 0.72, borderRadius: radius.sm },
  cellActive: { borderColor: c.accent, backgroundColor: c.card },
  cellError: { borderColor: c.danger },
  char: { ...type.title1, color: c.text, fontVariant: ['tabular-nums'] },
  hidden: { position: 'absolute', top: 0, left: 0, right: 0, bottom: 0, opacity: 0.015, color: 'transparent' },
  error: { ...type.footnote, color: c.danger },
}));
