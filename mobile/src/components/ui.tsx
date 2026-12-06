// Lesson 14: the building blocks every screen uses. Like an HTML page made of <div>, <p>, <input>
// and <button>, a React Native screen is made of <View>, <Text>, <TextInput> and <Pressable>.
// We style them once here so every screen looks the same.

import { type ReactNode } from 'react';
import {
  ActivityIndicator,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
  type TextInputProps,
} from 'react-native';

export const colours = {
  brand: '#1F6FEB',
  text: '#1B1F24',
  muted: '#5A6270',
  line: '#D8DEE4',
  background: '#F6F8FA',
  card: '#FFFFFF',
  danger: '#C62828',
  good: '#2E7D32',
};

/** A whole screen that scrolls, with some space around the edges. */
export function Screen({ children }: { children: ReactNode }) {
  return (
    <ScrollView style={styles.screen} contentContainerStyle={styles.screenInside} keyboardShouldPersistTaps="handled">
      {children}
    </ScrollView>
  );
}

export function Title({ children }: { children: ReactNode }) {
  return <Text style={styles.title}>{children}</Text>;
}

export function Body({ children, muted }: { children: ReactNode; muted?: boolean }) {
  return <Text style={[styles.body, muted && styles.muted]}>{children}</Text>;
}

type ButtonProps = {
  label: string;
  onPress: () => void;
  kind?: 'primary' | 'secondary' | 'danger';
  busy?: boolean;
  disabled?: boolean;
};

/** A big, easy-to-tap button. While `busy`, it shows a spinner and can't be tapped twice. */
export function Button({ label, onPress, kind = 'primary', busy, disabled }: ButtonProps) {
  const off = busy || disabled;
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityState={{ disabled: off, busy }}
      onPress={onPress}
      disabled={off}
      style={({ pressed }) => [styles.button, styles[kind], pressed && styles.pressed, off && styles.off]}
    >
      {busy ? (
        <ActivityIndicator color={kind === 'secondary' ? colours.brand : '#fff'} />
      ) : (
        <Text style={[styles.buttonText, kind === 'secondary' && styles.secondaryText]}>{label}</Text>
      )}
    </Pressable>
  );
}

type FieldProps = TextInputProps & { label: string; error?: string };

/** A labelled text box, with the server's message for it underneath (lesson 2's field errors). */
export function Field({ label, error, style, ...input }: FieldProps) {
  return (
    <View style={styles.field}>
      <Text style={styles.label}>{label}</Text>
      <TextInput
        accessibilityLabel={label}
        placeholderTextColor={colours.muted}
        style={[styles.input, error ? styles.inputError : null, style]}
        {...input}
      />
      {error ? <Text style={styles.error}>{error}</Text> : null}
    </View>
  );
}

export function ErrorText({ message }: { message: string | null }) {
  return message ? (
    <Text accessibilityRole="alert" style={styles.errorBox}>
      {message}
    </Text>
  ) : null;
}

export function Card({ children, onPress }: { children: ReactNode; onPress?: () => void }) {
  if (!onPress) {
    return <View style={styles.card}>{children}</View>;
  }
  return (
    <Pressable onPress={onPress} style={({ pressed }) => [styles.card, pressed && styles.pressed]}>
      {children}
    </Pressable>
  );
}

/** Small round labels like "HELD" or "SUBMITTED". */
export function Pill({ text, tone = 'muted' }: { text: string; tone?: 'muted' | 'good' | 'danger' | 'brand' }) {
  const colour = tone === 'muted' ? colours.muted : colours[tone];
  return <Text style={[styles.pill, { color: colour, borderColor: colour }]}>{text}</Text>;
}

/** A row of choices where one is picked (categories, statuses). */
export function Choices<T extends string>({
  options,
  value,
  onChange,
  label,
}: {
  options: T[];
  value: T | null;
  onChange: (value: T | null) => void;
  label: (value: T) => string;
}) {
  return (
    <View style={styles.choices}>
      {options.map((option) => (
        <Pressable
          key={option}
          accessibilityRole="button"
          accessibilityState={{ selected: option === value }}
          onPress={() => onChange(option === value ? null : option)}
          style={[styles.choice, option === value && styles.choiceOn]}
        >
          <Text style={[styles.choiceText, option === value && styles.choiceTextOn]}>{label(option)}</Text>
        </Pressable>
      ))}
    </View>
  );
}

export function Loading() {
  return (
    <View style={styles.loading}>
      <ActivityIndicator size="large" color={colours.brand} />
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: colours.background },
  screenInside: { padding: 16, gap: 12, paddingBottom: 48 },
  title: { fontSize: 24, fontWeight: '700', color: colours.text },
  body: { fontSize: 16, lineHeight: 22, color: colours.text },
  muted: { color: colours.muted },
  button: { minHeight: 48, borderRadius: 10, alignItems: 'center', justifyContent: 'center', paddingHorizontal: 16 },
  primary: { backgroundColor: colours.brand },
  secondary: { backgroundColor: 'transparent', borderWidth: 1, borderColor: colours.brand },
  danger: { backgroundColor: colours.danger },
  pressed: { opacity: 0.7 },
  off: { opacity: 0.5 },
  buttonText: { color: '#fff', fontSize: 16, fontWeight: '600' },
  secondaryText: { color: colours.brand },
  field: { gap: 4 },
  label: { fontSize: 14, fontWeight: '600', color: colours.text },
  input: {
    minHeight: 48,
    borderWidth: 1,
    borderColor: colours.line,
    borderRadius: 8,
    paddingHorizontal: 12,
    fontSize: 16,
    backgroundColor: colours.card,
    color: colours.text,
  },
  inputError: { borderColor: colours.danger },
  error: { color: colours.danger, fontSize: 14 },
  errorBox: { color: colours.danger, backgroundColor: '#FDECEA', padding: 12, borderRadius: 8, fontSize: 15 },
  card: { backgroundColor: colours.card, borderRadius: 12, padding: 14, gap: 6, borderWidth: 1, borderColor: colours.line },
  pill: { alignSelf: 'flex-start', borderWidth: 1, borderRadius: 999, paddingHorizontal: 8, paddingVertical: 2, fontSize: 12, fontWeight: '600' },
  choices: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
  choice: { borderWidth: 1, borderColor: colours.line, borderRadius: 999, paddingHorizontal: 12, paddingVertical: 8, backgroundColor: colours.card },
  choiceOn: { backgroundColor: colours.brand, borderColor: colours.brand },
  choiceText: { color: colours.text },
  choiceTextOn: { color: '#fff' },
  loading: { flex: 1, alignItems: 'center', justifyContent: 'center', padding: 32 },
});
