// The building blocks every screen uses, in an Apple style: large titles, grouped lists, rounded
// controls, Inter type and a 4-point grid. Colours follow the phone's light/dark setting.

import { Children, Fragment, type ReactNode } from 'react';
import {
  ActivityIndicator,
  Pressable,
  ScrollView,
  Text,
  TextInput,
  View,
  type StyleProp,
  type TextInputProps,
  type ViewStyle,
} from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { radius, space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';
import { Icon, type IconName } from './Icon';

// ---------------------------------------------------------------- screens and titles

type ScreenProps = {
  children: ReactNode;
  /** Pale grouped background, for screens made of grouped lists. */
  grouped?: boolean;
  /** Leave room at the top for the status bar (screens without a navigation bar). */
  topInset?: boolean;
};

/** A whole screen that scrolls. */
export function Screen({ children, grouped, topInset }: ScreenProps) {
  const s = useStyles();
  const insets = useSafeAreaInsets();
  return (
    <ScrollView
      style={grouped ? s.groupedScreen : s.screen}
      contentContainerStyle={[s.screenInside, topInset && { paddingTop: insets.top + space.sm }]}
      contentInsetAdjustmentBehavior="automatic"
      keyboardShouldPersistTaps="handled"
      keyboardDismissMode="on-drag"
    >
      {children}
    </ScrollView>
  );
}

/** The big bold title at the top of a tab, with an optional line under it. */
export function LargeTitle({ title, subtitle, right }: { title: string; subtitle?: string; right?: ReactNode }) {
  const s = useStyles();
  return (
    <View style={s.largeTitleRow}>
      <View style={s.flex}>
        <Text style={s.largeTitle} accessibilityRole="header">
          {title}
        </Text>
        {subtitle ? <Text style={s.subtitle}>{subtitle}</Text> : null}
      </View>
      {right}
    </View>
  );
}

export function Title({ children }: { children: ReactNode }) {
  const s = useStyles();
  return (
    <Text style={s.title} accessibilityRole="header">
      {children}
    </Text>
  );
}

export function Heading({ children }: { children: ReactNode }) {
  const s = useStyles();
  return <Text style={s.heading}>{children}</Text>;
}

export function Body({ children, muted, center }: { children: ReactNode; muted?: boolean; center?: boolean }) {
  const s = useStyles();
  return <Text style={[s.body, muted && s.muted, center && s.center]}>{children}</Text>;
}

export function Caption({ children }: { children: ReactNode }) {
  const s = useStyles();
  return <Text style={s.caption}>{children}</Text>;
}

// ---------------------------------------------------------------- buttons

type ButtonProps = {
  label: string;
  onPress: () => void;
  kind?: 'primary' | 'secondary' | 'plain' | 'danger';
  icon?: IconName;
  busy?: boolean;
  disabled?: boolean;
};

/** A big, easy-to-tap button. While `busy`, it shows a spinner and can't be tapped twice. */
export function Button({ label, onPress, kind = 'primary', icon, busy, disabled }: ButtonProps) {
  const s = useStyles();
  const c = useColours();
  const off = busy || disabled;
  const textColour = kind === 'primary' ? c.onPrimary : kind === 'danger' ? c.danger : c.primary;
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={label}
      accessibilityState={{ disabled: off, busy }}
      onPress={onPress}
      disabled={off}
      style={({ pressed }) => [s.button, s[kind], pressed && s.pressed, off && s.off]}
    >
      {busy ? (
        <ActivityIndicator color={textColour} />
      ) : (
        <View style={s.buttonInside}>
          {icon ? <Icon name={icon} size={18} color={textColour} /> : null}
          <Text style={[s.buttonText, { color: textColour }]}>{label}</Text>
        </View>
      )}
    </Pressable>
  );
}

/** A round icon-only button. It still needs a label, for screen readers. */
export function IconButton({ icon, label, onPress }: { icon: IconName; label: string; onPress: () => void }) {
  const s = useStyles();
  const c = useColours();
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={label}
      onPress={onPress}
      hitSlop={8}
      style={({ pressed }) => [s.iconButton, pressed && s.pressed]}
    >
      <Icon name={icon} size={20} color={c.primary} />
    </Pressable>
  );
}

// ---------------------------------------------------------------- text boxes

type FieldProps = TextInputProps & { label: string; error?: string; hint?: string };

/** A labelled text box. Its error appears right underneath, where the person is looking. */
export function Field({ label, error, hint, style, multiline, ...input }: FieldProps) {
  const s = useStyles();
  const c = useColours();
  return (
    <View style={s.field}>
      <Text style={s.label}>{label}</Text>
      <TextInput
        accessibilityLabel={label}
        accessibilityHint={hint}
        placeholderTextColor={c.textSecondary}
        multiline={multiline}
        style={[s.input, multiline && s.inputMultiline, error ? s.inputError : null, style]}
        {...input}
      />
      {error ? (
        <Text style={s.fieldError} accessibilityLiveRegion="polite">
          {error}
        </Text>
      ) : hint ? (
        <Text style={s.hint}>{hint}</Text>
      ) : null}
    </View>
  );
}

type SearchBarProps = {
  value: string;
  onChangeText: (text: string) => void;
  onSubmit?: () => void;
  placeholder: string;
  autoFocus?: boolean;
};

/** The rounded search field with a magnifying glass and a clear button. */
export function SearchBar({ value, onChangeText, onSubmit, placeholder, autoFocus }: SearchBarProps) {
  const s = useStyles();
  const c = useColours();
  return (
    <View style={s.search}>
      <Icon name="search" size={18} color={c.textSecondary} />
      <TextInput
        accessibilityLabel={placeholder}
        style={s.searchInput}
        value={value}
        onChangeText={onChangeText}
        onSubmitEditing={onSubmit}
        placeholder={placeholder}
        placeholderTextColor={c.textSecondary}
        returnKeyType="search"
        autoCorrect={false}
        autoCapitalize="none"
        autoFocus={autoFocus}
        clearButtonMode="while-editing"
      />
    </View>
  );
}

/** A problem with the last action, shown next to the button that caused it. */
export function ErrorText({ message }: { message: string | null }) {
  const s = useStyles();
  const c = useColours();
  if (!message) {
    return null;
  }
  return (
    <View style={s.errorBox} accessibilityRole="alert" accessibilityLiveRegion="polite">
      <Icon name="error" size={18} color={c.danger} />
      <Text style={s.errorText}>{message}</Text>
    </View>
  );
}

// ---------------------------------------------------------------- cards and lists

export function Card({ children, onPress, style }: { children: ReactNode; onPress?: () => void; style?: StyleProp<ViewStyle> }) {
  const s = useStyles();
  if (!onPress) {
    return <View style={[s.card, style]}>{children}</View>;
  }
  return (
    <Pressable accessibilityRole="button" onPress={onPress} style={({ pressed }) => [s.card, style, pressed && s.pressed]}>
      {children}
    </Pressable>
  );
}

/** An iOS-style inset grouped list: a small heading, rows with lines between, and a note underneath. */
export function Section({ title, footer, children }: { title?: string; footer?: string; children: ReactNode }) {
  const s = useStyles();
  const rows = Children.toArray(children).filter(Boolean);
  return (
    <View style={s.section}>
      {title ? <Text style={s.sectionTitle}>{title.toUpperCase()}</Text> : null}
      <View style={s.sectionBody}>
        {rows.map((row, index) => (
          <Fragment key={index}>
            {index > 0 ? <View style={s.separator} /> : null}
            {row}
          </Fragment>
        ))}
      </View>
      {footer ? <Text style={s.sectionFooter}>{footer}</Text> : null}
    </View>
  );
}

type RowProps = {
  title: string;
  subtitle?: string;
  value?: string;
  icon?: IconName;
  /** Colour behind the icon. Defaults to the accent colour. */
  iconTint?: string;
  onPress?: () => void;
  destructive?: boolean;
  /** Hide the arrow on the right (for actions that don't open another screen). */
  noChevron?: boolean;
  right?: ReactNode;
};

/** One line in a Section. */
export function Row({ title, subtitle, value, icon, iconTint, onPress, destructive, noChevron, right }: RowProps) {
  const s = useStyles();
  const c = useColours();
  const inside = (
    <>
      {icon ? (
        <View style={[s.rowIcon, { backgroundColor: destructive ? c.danger : (iconTint ?? c.accent) }]}>
          <Icon name={icon} size={16} color="#FFFFFF" />
        </View>
      ) : null}
      <View style={s.flex}>
        <Text style={[s.rowTitle, destructive && { color: c.danger }]}>{title}</Text>
        {subtitle ? <Text style={s.rowSubtitle}>{subtitle}</Text> : null}
      </View>
      {value ? <Text style={s.rowValue}>{value}</Text> : null}
      {right}
      {onPress && !noChevron ? <Icon name="chevron" size={14} color={c.textSecondary} /> : null}
    </>
  );
  if (!onPress) {
    return <View style={s.row}>{inside}</View>;
  }
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={subtitle ? `${title}, ${subtitle}` : title}
      onPress={onPress}
      style={({ pressed }) => [s.row, pressed && s.rowPressed]}
    >
      {inside}
    </Pressable>
  );
}

type Tone = 'muted' | 'good' | 'danger' | 'brand' | 'highlight';

/** Small round labels like "Held" or "Approved". */
export function Pill({ text, tone = 'muted' }: { text: string; tone?: Tone }) {
  const s = useStyles();
  const c = useColours();
  const colour = { muted: c.textSecondary, good: c.success, danger: c.danger, brand: c.primary, highlight: c.highlight }[tone];
  return (
    <View style={[s.pill, { borderColor: colour }]}>
      <Text style={[s.pillText, { color: colour }]}>{text}</Text>
    </View>
  );
}

/** A sideways-scrolling row of choices where at most one is picked (categories, statuses). */
export function Choices<T extends string>({
  options,
  value,
  onChange,
  label,
  allLabel,
}: {
  options: T[];
  value: T | null;
  onChange: (value: T | null) => void;
  label: (value: T) => string;
  /** Adds an "All" choice first, picked when value is null. */
  allLabel?: string;
}) {
  const s = useStyles();
  const chip = (key: string, text: string, on: boolean, press: () => void) => (
    <Pressable
      key={key}
      accessibilityRole="button"
      accessibilityState={{ selected: on }}
      onPress={press}
      style={[s.choice, on && s.choiceOn]}
    >
      <Text style={[s.choiceText, on && s.choiceTextOn]}>{text}</Text>
    </Pressable>
  );
  return (
    <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={s.choices}>
      {allLabel ? chip('__all', allLabel, value === null, () => onChange(null)) : null}
      {options.map((option) =>
        chip(option, label(option), option === value, () => onChange(option === value && !allLabel ? null : option)),
      )}
    </ScrollView>
  );
}

// ---------------------------------------------------------------- waiting and empty

export function Loading() {
  const s = useStyles();
  const c = useColours();
  return (
    <View style={s.loading}>
      <ActivityIndicator size="large" color={c.accent} />
    </View>
  );
}

/** Grey shapes in the place of list rows while they load, so the page doesn't jump. */
export function SkeletonList({ rows = 4 }: { rows?: number }) {
  const s = useStyles();
  return (
    <View style={s.skeletonList} accessibilityLabel="Loading" accessible>
      {Array.from({ length: rows }, (_, i) => (
        <View key={i} style={s.skeletonRow}>
          <View style={s.skeletonThumb} />
          <View style={s.flex}>
            <View style={[s.skeletonLine, { width: '70%' }]} />
            <View style={[s.skeletonLine, { width: '45%' }]} />
          </View>
        </View>
      ))}
    </View>
  );
}

type EmptyProps = { icon: IconName; title: string; message?: string; action?: ReactNode };

export function EmptyState({ icon, title, message, action }: EmptyProps) {
  const s = useStyles();
  const c = useColours();
  return (
    <View style={s.empty}>
      <View style={s.emptyIcon}>
        <Icon name={icon} size={28} color={c.accent} />
      </View>
      <Text style={s.emptyTitle}>{title}</Text>
      {message ? <Text style={[s.body, s.muted, s.center]}>{message}</Text> : null}
      {action}
    </View>
  );
}

// ---------------------------------------------------------------- styles

const useStyles = makeStyles((c) => ({
  flex: { flex: 1 },
  screen: { flex: 1, backgroundColor: c.background },
  groupedScreen: { flex: 1, backgroundColor: c.grouped },
  screenInside: { padding: space.lg, gap: space.md, paddingBottom: space.xxl * 2 },
  largeTitleRow: { flexDirection: 'row', alignItems: 'flex-end', gap: space.md, paddingTop: space.sm, paddingBottom: space.xs },
  largeTitle: { ...type.largeTitle, color: c.text },
  subtitle: { ...type.subhead, color: c.textSecondary, marginTop: space.xs },
  title: { ...type.title2, color: c.text },
  heading: { ...type.headline, color: c.text },
  body: { ...type.body, color: c.text },
  muted: { color: c.textSecondary },
  center: { textAlign: 'center' },
  caption: { ...type.caption, color: c.textSecondary },

  button: {
    minHeight: 52,
    borderRadius: radius.md,
    alignItems: 'center',
    justifyContent: 'center',
    paddingHorizontal: space.lg,
  },
  buttonInside: { flexDirection: 'row', alignItems: 'center', gap: space.sm },
  primary: { backgroundColor: c.primary },
  secondary: { backgroundColor: c.accentSoft, borderWidth: 1, borderColor: c.border },
  plain: { backgroundColor: 'transparent', minHeight: 44 },
  danger: { backgroundColor: 'transparent', borderWidth: 1, borderColor: c.danger },
  pressed: { opacity: 0.6 },
  off: { opacity: 0.5 },
  buttonText: { ...type.headline },
  iconButton: {
    width: 36,
    height: 36,
    borderRadius: radius.full,
    backgroundColor: c.accentSoft,
    alignItems: 'center',
    justifyContent: 'center',
  },

  field: { gap: space.xs },
  label: { ...type.footnote, fontFamily: type.headline.fontFamily, color: c.textSecondary },
  input: {
    ...type.body,
    minHeight: 52,
    borderWidth: 1,
    borderColor: c.border,
    borderRadius: radius.sm,
    paddingHorizontal: space.md,
    backgroundColor: c.card,
    color: c.text,
  },
  inputMultiline: { minHeight: 112, paddingTop: space.md, textAlignVertical: 'top' },
  inputError: { borderColor: c.danger },
  fieldError: { ...type.footnote, color: c.danger },
  hint: { ...type.footnote, color: c.textSecondary },

  search: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: space.sm,
    minHeight: 44,
    borderRadius: radius.sm,
    paddingHorizontal: space.md,
    backgroundColor: c.scheme === 'dark' ? c.card : c.accentSoft,
    borderWidth: 1,
    borderColor: c.border,
  },
  searchInput: { ...type.body, flex: 1, color: c.text, paddingVertical: space.sm },

  errorBox: {
    flexDirection: 'row',
    gap: space.sm,
    alignItems: 'flex-start',
    padding: space.md,
    borderRadius: radius.sm,
    borderWidth: 1,
    borderColor: c.danger,
    backgroundColor: c.card,
  },
  errorText: { ...type.subhead, color: c.danger, flex: 1 },

  card: {
    backgroundColor: c.card,
    borderRadius: radius.md,
    padding: space.lg,
    gap: space.sm,
    borderWidth: 1,
    borderColor: c.border,
  },

  section: { gap: space.sm },
  sectionTitle: { ...type.caption, color: c.textSecondary, paddingHorizontal: space.lg },
  sectionBody: { backgroundColor: c.card, borderRadius: radius.md, borderWidth: 1, borderColor: c.border, overflow: 'hidden' },
  sectionFooter: { ...type.footnote, color: c.textSecondary, paddingHorizontal: space.lg },
  separator: { height: 1, backgroundColor: c.border, marginLeft: space.lg },
  row: { flexDirection: 'row', alignItems: 'center', gap: space.md, minHeight: 52, paddingHorizontal: space.lg, paddingVertical: space.md },
  rowPressed: { backgroundColor: c.accentSoft },
  rowIcon: { width: 32, height: 32, borderRadius: 8, alignItems: 'center', justifyContent: 'center' },
  rowTitle: { ...type.body, color: c.text },
  rowSubtitle: { ...type.footnote, color: c.textSecondary, marginTop: 2 },
  rowValue: { ...type.subhead, color: c.textSecondary },

  pill: { alignSelf: 'flex-start', borderWidth: 1, borderRadius: radius.full, paddingHorizontal: space.sm, paddingVertical: 2 },
  pillText: { ...type.caption },

  choices: { gap: space.sm, paddingVertical: space.xs },
  choice: {
    borderWidth: 1,
    borderColor: c.border,
    borderRadius: radius.full,
    paddingHorizontal: space.md,
    paddingVertical: space.sm,
    backgroundColor: c.card,
  },
  choiceOn: { backgroundColor: c.primary, borderColor: c.primary },
  choiceText: { ...type.subhead, color: c.text },
  choiceTextOn: { color: c.onPrimary, fontFamily: type.headline.fontFamily },

  loading: { flex: 1, alignItems: 'center', justifyContent: 'center', padding: space.xxl, backgroundColor: c.background },
  skeletonList: { gap: space.md },
  skeletonRow: { flexDirection: 'row', gap: space.md, alignItems: 'center' },
  skeletonThumb: { width: 56, height: 56, borderRadius: radius.sm, backgroundColor: c.border },
  skeletonLine: { height: 12, borderRadius: 6, backgroundColor: c.border, marginVertical: 4 },

  empty: { alignItems: 'center', gap: space.md, paddingVertical: space.xxl, paddingHorizontal: space.lg },
  emptyIcon: { width: 64, height: 64, borderRadius: radius.full, backgroundColor: c.accentSoft, alignItems: 'center', justifyContent: 'center' },
  emptyTitle: { ...type.title2, color: c.text, textAlign: 'center' },
}));
