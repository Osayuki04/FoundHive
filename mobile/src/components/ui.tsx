// The building blocks every screen uses. White paper, near-black pill buttons, mist fields with a
// cyan focus ring, Bricolage Grotesque headings and a 4-point grid. Motion is short and calm, and
// Reanimated turns it off when the phone asks for reduced motion.

import { Children, Fragment, useEffect, useState, type ReactNode } from 'react';
import {
  ActivityIndicator,
  Platform,
  Pressable,
  ScrollView,
  Text,
  TextInput,
  View,
  type StyleProp,
  type TextInputProps,
  type ViewStyle,
} from 'react-native';
import { Image } from 'expo-image';
import Animated, {
  FadeInDown,
  ReduceMotion,
  useAnimatedStyle,
  useSharedValue,
  withRepeat,
  withSequence,
  withSpring,
  withTiming,
} from 'react-native-reanimated';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { motion, radius, space, useTabBarSpace, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';
import type { AppImage } from '@/lib/images';
import { Icon, type IconName } from './Icon';

const AnimatedPressable = Animated.createAnimatedComponent(Pressable);

// ---------------------------------------------------------------- motion helpers

/** Fades in and rises a few points. `index` staggers a list so it arrives in order. */
export function FadeIn({ children, index = 0, style }: { children: ReactNode; index?: number; style?: StyleProp<ViewStyle> }) {
  // On the web, Reanimated leaves absolutely-placed copies behind when a list re-renders. The app is
  // for phones; the web build is only for quick previews, so it skips the entrance there.
  if (Platform.OS === 'web') {
    return <View style={style}>{children}</View>;
  }
  return (
    <Animated.View
      style={style}
      entering={FadeInDown.duration(motion.enter)
        .delay(Math.min(index, 8) * motion.stagger)
        .withInitialValues({ transform: [{ translateY: 10 }] })
        .reduceMotion(ReduceMotion.System)}
    >
      {children}
    </Animated.View>
  );
}

/** A Pressable that shrinks a little while held, then springs back. */
export function PressableScale({
  children,
  style,
  onPress,
  disabled,
  accessibilityLabel,
  accessibilityRole = 'button',
  accessibilityState,
  accessibilityHint,
  hitSlop,
  scaleTo = 0.97,
}: {
  children: ReactNode;
  style?: StyleProp<ViewStyle>;
  onPress?: () => void;
  disabled?: boolean;
  accessibilityLabel?: string;
  accessibilityRole?: 'button' | 'link' | 'search' | 'tab';
  accessibilityState?: { disabled?: boolean; busy?: boolean; selected?: boolean };
  accessibilityHint?: string;
  hitSlop?: number;
  scaleTo?: number;
}) {
  const scale = useSharedValue(1);
  const animated = useAnimatedStyle(() => ({ transform: [{ scale: scale.get() }] }));
  return (
    <AnimatedPressable
      accessibilityRole={accessibilityRole}
      accessibilityLabel={accessibilityLabel}
      accessibilityState={accessibilityState}
      accessibilityHint={accessibilityHint}
      hitSlop={hitSlop}
      disabled={disabled}
      onPress={onPress}
      onPressIn={() => {
        scale.set(withTiming(scaleTo, { duration: motion.press, reduceMotion: ReduceMotion.System }));
      }}
      onPressOut={() => {
        scale.set(withSpring(1, { damping: 18, stiffness: 320, reduceMotion: ReduceMotion.System }));
      }}
      style={[style, animated]}
    >
      {children}
    </AnimatedPressable>
  );
}

// ---------------------------------------------------------------- screens and titles

type ScreenProps = {
  children: ReactNode;
  /** Pale grouped background, for screens made of cards and lists. */
  grouped?: boolean;
  /** Leave room at the top for the status bar (screens without a navigation bar). */
  topInset?: boolean;
  /** A tab screen: leave room at the bottom for the floating tab bar. */
  tab?: boolean;
  /** Buttons that stay at the bottom while the rest scrolls. */
  footer?: ReactNode;
  /** No side padding, for screens that start with a full-width photo. */
  bleed?: boolean;
};

/** A whole screen that scrolls, with an optional bar of buttons fixed to the bottom. */
export function Screen({ children, grouped, topInset, tab, footer, bleed }: ScreenProps) {
  const s = useStyles();
  const insets = useSafeAreaInsets();
  const tabSpace = useTabBarSpace();
  return (
    <View style={grouped ? s.groupedScreen : s.screen}>
      <ScrollView
        style={s.flex}
        contentContainerStyle={[
          bleed ? s.screenBleed : s.screenInside,
          topInset && { paddingTop: insets.top + space.md },
          tab && { paddingBottom: tabSpace },
          footer ? { paddingBottom: space.xl } : null,
        ]}
        contentInsetAdjustmentBehavior="automatic"
        automaticallyAdjustKeyboardInsets
        keyboardShouldPersistTaps="handled"
        keyboardDismissMode="on-drag"
      >
        {children}
      </ScrollView>
      {footer ? <View style={[s.footer, { paddingBottom: Math.max(insets.bottom, space.lg) }]}>{footer}</View> : null}
    </View>
  );
}

/** The big title at the top of a tab, with an optional small line above and under it. */
export function LargeTitle({
  title,
  subtitle,
  eyebrow,
  right,
}: {
  title: string;
  subtitle?: string;
  eyebrow?: string;
  right?: ReactNode;
}) {
  const s = useStyles();
  return (
    <View style={s.largeTitleRow}>
      <View style={s.flex}>
        {eyebrow ? <Text style={s.eyebrow}>{eyebrow.toUpperCase()}</Text> : null}
        <Text style={s.largeTitle} accessibilityRole="header">
          {title}
        </Text>
        {subtitle ? <Text style={s.subtitle}>{subtitle}</Text> : null}
      </View>
      {right}
    </View>
  );
}

export function Title({ children, center }: { children: ReactNode; center?: boolean }) {
  const s = useStyles();
  return (
    <Text style={[s.title, center && s.center]} accessibilityRole="header">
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

export function Caption({ children, danger }: { children: ReactNode; danger?: boolean }) {
  const s = useStyles();
  const c = useColours();
  return <Text style={[s.caption, danger && { color: c.danger }]}>{children}</Text>;
}

/** Small capitals above a group of things. */
export function Eyebrow({ children, right }: { children: string; right?: ReactNode }) {
  const s = useStyles();
  return (
    <View style={s.eyebrowRow}>
      <Text style={[s.eyebrow, s.flex]}>{children.toUpperCase()}</Text>
      {right}
    </View>
  );
}

// ---------------------------------------------------------------- buttons

type ButtonKind = 'primary' | 'accent' | 'highlight' | 'secondary' | 'soft' | 'plain' | 'danger';

type ButtonProps = {
  label: string;
  onPress: () => void;
  kind?: ButtonKind;
  icon?: IconName;
  /** Something drawn before the label instead of an icon, like a provider's logo. */
  leading?: ReactNode;
  busy?: boolean;
  disabled?: boolean;
  /** Shrink to fit the label instead of filling the width. */
  compact?: boolean;
  style?: StyleProp<ViewStyle>;
};

/** A big, round, easy-to-tap button. While `busy`, it shows a spinner and can't be tapped twice. */
export function Button({ label, onPress, kind = 'primary', icon, leading, busy, disabled, compact, style }: ButtonProps) {
  const s = useStyles();
  const c = useColours();
  const off = busy || disabled;
  const textColour = {
    primary: c.onPrimary,
    accent: c.onAccent,
    highlight: c.onHighlight,
    secondary: c.text,
    soft: c.text,
    plain: c.link,
    danger: c.danger,
  }[kind];
  return (
    <PressableScale
      accessibilityLabel={label}
      accessibilityState={{ disabled: off, busy }}
      onPress={onPress}
      disabled={off}
      style={[s.button, s[kind], compact && s.compact, off && s.off, style]}
    >
      {busy ? (
        <ActivityIndicator color={textColour} />
      ) : (
        <View style={s.buttonInside}>
          {leading ?? (icon ? <Icon name={icon} size={18} color={textColour} /> : null)}
          <Text style={[s.buttonText, { color: textColour }]}>{label}</Text>
        </View>
      )}
    </PressableScale>
  );
}

/** A round icon-only button. It still needs a label, for screen readers. */
export function IconButton({
  icon,
  label,
  onPress,
  tone = 'soft',
}: {
  icon: IconName;
  label: string;
  onPress: () => void;
  /** 'float' sits on top of a photo. */
  tone?: 'soft' | 'float';
}) {
  const s = useStyles();
  const c = useColours();
  return (
    <PressableScale accessibilityLabel={label} onPress={onPress} hitSlop={8} scaleTo={0.9} style={[s.iconButton, tone === 'float' && s.iconFloat]}>
      <Icon name={icon} size={18} color={tone === 'float' ? '#0A1630' : c.text} />
    </PressableScale>
  );
}

/** A thin line with a word in the middle, between two ways of doing the same thing. */
export function OrDivider({ label = 'or' }: { label?: string }) {
  const s = useStyles();
  return (
    <View style={s.orRow} accessibilityElementsHidden importantForAccessibility="no-hide-descendants">
      <View style={s.orLine} />
      <Text style={s.orText}>{label}</Text>
      <View style={s.orLine} />
    </View>
  );
}

// ---------------------------------------------------------------- text boxes

type FieldProps = TextInputProps & {
  label: string;
  error?: string;
  hint?: string;
  optional?: boolean;
  /** For passwords: an eye button that shows what was typed. */
  revealable?: boolean;
};

/** A labelled text box on mist. Cyan ring while typing, error right underneath. */
export function Field({ label, error, hint, optional, revealable, secureTextEntry, style, multiline, onFocus, onBlur, ...input }: FieldProps) {
  const s = useStyles();
  const c = useColours();
  const [focused, setFocused] = useState(false);
  const [revealed, setRevealed] = useState(false);
  return (
    <View style={s.field}>
      <View style={s.labelRow}>
        <Text style={s.label}>{label}</Text>
        {optional ? <Text style={s.optional}>Optional</Text> : null}
      </View>
      <TextInput
        accessibilityLabel={label}
        accessibilityHint={hint}
        placeholderTextColor={c.textTertiary}
        multiline={multiline}
        onFocus={(e) => {
          setFocused(true);
          onFocus?.(e);
        }}
        onBlur={(e) => {
          setFocused(false);
          onBlur?.(e);
        }}
        secureTextEntry={secureTextEntry && !revealed}
        style={[s.input, multiline && s.inputMultiline, focused && s.inputFocused, error ? s.inputError : null, revealable && s.inputWithEye, style]}
        {...input}
      />
      {revealable ? (
        <Pressable
          accessibilityRole="button"
          accessibilityLabel={revealed ? 'Hide password' : 'Show password'}
          hitSlop={8}
          onPress={() => setRevealed(!revealed)}
          style={s.eye}
        >
          <Icon name={revealed ? 'eyeOff' : 'eye'} size={20} color={c.textSecondary} />
        </Pressable>
      ) : null}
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

/** The round search field with a magnifying glass and a clear button. */
export function SearchBar({ value, onChangeText, onSubmit, placeholder, autoFocus }: SearchBarProps) {
  const s = useStyles();
  const c = useColours();
  const [focused, setFocused] = useState(false);
  return (
    <View style={[s.search, focused && s.inputFocused]}>
      <Icon name="search" size={18} color={c.textSecondary} />
      <TextInput
        accessibilityLabel={placeholder}
        style={s.searchInput}
        value={value}
        onChangeText={onChangeText}
        onSubmitEditing={onSubmit}
        onFocus={() => setFocused(true)}
        onBlur={() => setFocused(false)}
        placeholder={placeholder}
        placeholderTextColor={c.textTertiary}
        returnKeyType="search"
        autoCorrect={false}
        autoCapitalize="none"
        autoFocus={autoFocus}
      />
      {value ? (
        <Pressable accessibilityRole="button" accessibilityLabel="Clear search" hitSlop={10} onPress={() => onChangeText('')}>
          <View style={s.clear}>
            <Icon name="close" size={11} color={c.background} />
          </View>
        </Pressable>
      ) : null}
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

/** A quiet note with an icon: how something works, or what happens next. */
export function Note({ icon = 'info', title, children }: { icon?: IconName; title?: string; children: ReactNode }) {
  const s = useStyles();
  const c = useColours();
  return (
    <View style={s.note}>
      <Icon name={icon} size={18} color={c.selected} />
      <View style={s.flex}>
        {title ? <Text style={s.noteTitle}>{title}</Text> : null}
        <Text style={s.noteText}>{children}</Text>
      </View>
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
    <PressableScale onPress={onPress} scaleTo={0.985} style={[s.card, style]}>
      {children}
    </PressableScale>
  );
}

/** A rounded card of rows with lines between, a small heading above and a note underneath. */
export function Section({ title, footer, children }: { title?: string; footer?: string; children: ReactNode }) {
  const s = useStyles();
  const rows = Children.toArray(children).filter(Boolean);
  return (
    <View style={s.section}>
      {title ? <Text style={[s.eyebrow, s.sectionTitle]}>{title.toUpperCase()}</Text> : null}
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
  /** Colour behind the icon. Defaults to mist with a navy icon. */
  iconTint?: string;
  /** Colour of the icon itself when iconTint is set. */
  iconColor?: string;
  onPress?: () => void;
  destructive?: boolean;
  /** Hide the arrow on the right (for actions that don't open another screen). */
  noChevron?: boolean;
  right?: ReactNode;
};

/** One line in a Section. */
export function Row({ title, subtitle, value, icon, iconTint, iconColor, onPress, destructive, noChevron, right }: RowProps) {
  const s = useStyles();
  const c = useColours();
  const inside = (
    <>
      {icon ? (
        <View style={[s.rowIcon, { backgroundColor: destructive ? c.dangerSoft : (iconTint ?? c.accentSoft) }]}>
          <Icon name={icon} size={17} color={destructive ? c.danger : (iconColor ?? (iconTint ? '#FFFFFF' : c.selected))} />
        </View>
      ) : null}
      <View style={s.flex}>
        <Text style={[s.rowTitle, destructive && { color: c.danger }]} numberOfLines={2}>
          {title}
        </Text>
        {subtitle ? <Text style={s.rowSubtitle}>{subtitle}</Text> : null}
      </View>
      {value ? <Text style={s.rowValue}>{value}</Text> : null}
      {right}
      {onPress && !noChevron ? <Icon name="chevron" size={13} color={c.textTertiary} /> : null}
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

export type Tone = 'muted' | 'good' | 'danger' | 'brand' | 'highlight' | 'accent';

/** Small round labels like "Held" or "Approved", filled with a soft tint and a dot. */
export function Pill({ text, tone = 'muted' }: { text: string; tone?: Tone }) {
  const s = useStyles();
  const c = useColours();
  const [fg, bg] = {
    muted: [c.textSecondary, c.accentSoft],
    good: [c.success, c.successSoft],
    danger: [c.danger, c.dangerSoft],
    brand: [c.selected, c.accentSoft],
    highlight: [c.onHighlight, c.highlight],
    accent: [c.onAccent, c.accent],
  }[tone];
  return (
    <View style={[s.pill, { backgroundColor: bg }]}>
      <View style={[s.pillDot, { backgroundColor: fg }]} />
      <Text style={[s.pillText, { color: fg }]}>{text}</Text>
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
  icon,
  leading,
}: {
  options: T[];
  value: T | null;
  onChange: (value: T | null) => void;
  label: (value: T) => string;
  /** Adds an "All" choice first, picked when value is null. */
  allLabel?: string;
  /** An icon in front of each choice. */
  icon?: (value: T) => IconName;
  /** Something before the first choice, like a round filter button. */
  leading?: ReactNode;
}) {
  const s = useStyles();
  const c = useColours();
  const chip = (key: string, text: string, on: boolean, press: () => void, iconName?: IconName) => (
    <PressableScale
      key={key}
      accessibilityState={{ selected: on }}
      accessibilityLabel={text}
      onPress={press}
      scaleTo={0.94}
      style={[s.choice, on && s.choiceOn]}
    >
      {iconName ? <Icon name={iconName} size={14} color={on ? c.onSelected : c.textSecondary} /> : null}
      <Text style={[s.choiceText, on && s.choiceTextOn]}>{text}</Text>
    </PressableScale>
  );
  return (
    <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={s.choices} style={s.choicesScroll}>
      {leading}
      {allLabel ? chip('__all', allLabel, value === null, () => onChange(null)) : null}
      {options.map((option) =>
        chip(option, label(option), option === value, () => onChange(option === value && !allLabel ? null : option), icon?.(option)),
      )}
    </ScrollView>
  );
}

/** Two or three tabs in a rounded track. The white thumb slides to the picked one. */
export function Segmented<T extends string>({
  options,
  value,
  onChange,
  label,
}: {
  options: T[];
  value: T;
  onChange: (value: T) => void;
  label: (value: T) => string;
}) {
  const s = useStyles();
  const [width, setWidth] = useState(0);
  const index = Math.max(0, options.indexOf(value));
  const segment = width / options.length;
  const x = useSharedValue(0);
  useEffect(() => {
    x.set(withTiming(index * segment, { duration: 240, reduceMotion: ReduceMotion.System }));
  }, [index, segment, x]);
  const thumb = useAnimatedStyle(() => ({ transform: [{ translateX: x.get() }] }));
  return (
    <View style={s.segmented} onLayout={(e) => setWidth(e.nativeEvent.layout.width - 8)} accessibilityRole="tablist">
      {width > 0 ? <Animated.View style={[s.segmentThumb, { width: segment }, thumb]} /> : null}
      {options.map((option) => (
        <Pressable
          key={option}
          accessibilityRole="tab"
          accessibilityState={{ selected: option === value }}
          onPress={() => onChange(option)}
          style={s.segment}
        >
          <Text style={[s.segmentText, option === value && s.segmentTextOn]}>{label(option)}</Text>
        </Pressable>
      ))}
    </View>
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

/** A soft pulse in the shape of what's coming, so the page doesn't jump. */
function Shimmer({ style }: { style: StyleProp<ViewStyle> }) {
  const opacity = useSharedValue(1);
  useEffect(() => {
    opacity.set(
      withRepeat(
        withSequence(withTiming(0.45, { duration: 700 }), withTiming(1, { duration: 700 })),
        -1,
        false,
        undefined,
        ReduceMotion.System,
      ),
    );
  }, [opacity]);
  const animated = useAnimatedStyle(() => ({ opacity: opacity.get() }));
  return <Animated.View style={[style, animated]} />;
}

export function SkeletonList({ rows = 4 }: { rows?: number }) {
  const s = useStyles();
  return (
    <View style={s.skeletonList} accessibilityLabel="Loading" accessible>
      {Array.from({ length: rows }, (_, i) => (
        <View key={i} style={s.skeletonRow}>
          <Shimmer style={s.skeletonThumb} />
          <View style={s.flex}>
            <Shimmer style={[s.skeletonLine, { width: '70%' }]} />
            <Shimmer style={[s.skeletonLine, { width: '45%' }]} />
          </View>
        </View>
      ))}
    </View>
  );
}

/** Two columns of photo-shaped blocks, for grids that are loading. */
export function SkeletonGrid({ tiles = 4 }: { tiles?: number }) {
  const s = useStyles();
  return (
    <View style={s.skeletonGrid} accessibilityLabel="Loading" accessible>
      {Array.from({ length: tiles }, (_, i) => (
        <View key={i} style={s.skeletonTile}>
          <Shimmer style={s.skeletonPhoto} />
          <Shimmer style={[s.skeletonLine, { width: '75%' }]} />
          <Shimmer style={[s.skeletonLine, { width: '50%' }]} />
        </View>
      ))}
    </View>
  );
}

type EmptyProps = {
  icon?: IconName;
  /** A photo instead of the icon (one of the app's own images). */
  image?: AppImage;
  title: string;
  message?: string;
  action?: ReactNode;
};

/** One picture, one plain sentence, one thing to do. */
export function EmptyState({ icon, image, title, message, action }: EmptyProps) {
  const s = useStyles();
  const c = useColours();
  return (
    <FadeIn style={s.empty}>
      {image ? (
        <Image source={image} style={s.emptyImage} contentFit="cover" transition={200} accessible={false} />
      ) : icon ? (
        <View style={s.emptyIcon}>
          <Icon name={icon} size={28} color={c.selected} />
        </View>
      ) : null}
      <Text style={s.emptyTitle} accessibilityRole="header">
        {title}
      </Text>
      {message ? <Text style={[s.body, s.muted, s.center]}>{message}</Text> : null}
      {action ? <View style={s.emptyAction}>{action}</View> : null}
    </FadeIn>
  );
}

// ---------------------------------------------------------------- styles

const useStyles = makeStyles((c) => ({
  flex: { flex: 1 },
  screen: { flex: 1, backgroundColor: c.background },
  groupedScreen: { flex: 1, backgroundColor: c.grouped },
  screenInside: { padding: space.lg, gap: space.lg, paddingBottom: space.xxxl },
  screenBleed: { gap: space.lg, paddingBottom: space.xxxl },
  footer: {
    paddingHorizontal: space.lg,
    paddingTop: space.md,
    gap: space.sm,
    backgroundColor: c.background,
    borderTopWidth: 1,
    borderTopColor: c.border,
  },
  largeTitleRow: { flexDirection: 'row', alignItems: 'flex-end', gap: space.md, paddingTop: space.sm },
  largeTitle: { ...type.largeTitle, color: c.text },
  subtitle: { ...type.subhead, color: c.textSecondary, marginTop: space.xs },
  eyebrowRow: { flexDirection: 'row', alignItems: 'center', gap: space.md },
  eyebrow: { ...type.eyebrow, color: c.textTertiary, marginBottom: space.xs },
  title: { ...type.title1, color: c.text },
  heading: { ...type.title3, color: c.text },
  body: { ...type.body, color: c.text },
  muted: { color: c.textSecondary },
  center: { textAlign: 'center' },
  caption: { ...type.caption, color: c.textSecondary },

  button: {
    minHeight: 54,
    borderRadius: radius.full,
    alignItems: 'center',
    justifyContent: 'center',
    paddingHorizontal: space.xl,
  },
  compact: { minHeight: 44, alignSelf: 'flex-start', paddingHorizontal: space.lg },
  buttonInside: { flexDirection: 'row', alignItems: 'center', gap: space.sm },
  primary: { backgroundColor: c.primary },
  accent: { backgroundColor: c.accent },
  highlight: { backgroundColor: c.highlight },
  secondary: { backgroundColor: c.card, borderWidth: 1.5, borderColor: c.border },
  soft: { backgroundColor: c.field },
  plain: { backgroundColor: 'transparent', minHeight: 44 },
  danger: { backgroundColor: 'transparent', borderWidth: 1.5, borderColor: c.danger },
  off: { opacity: 0.4 },
  buttonText: { ...type.headline },
  iconButton: {
    width: 40,
    height: 40,
    borderRadius: radius.full,
    backgroundColor: c.field,
    alignItems: 'center',
    justifyContent: 'center',
  },
  iconFloat: {
    backgroundColor: 'rgba(255,255,255,0.92)',
    shadowColor: '#08090C',
    shadowOpacity: 0.12,
    shadowRadius: 8,
    shadowOffset: { width: 0, height: 2 },
    elevation: 3,
  },
  orRow: { flexDirection: 'row', alignItems: 'center', gap: space.md, marginVertical: space.xs },
  orLine: { flex: 1, height: 1, backgroundColor: c.border },
  orText: { ...type.footnote, color: c.textTertiary },

  field: { gap: space.sm },
  labelRow: { flexDirection: 'row', alignItems: 'baseline', justifyContent: 'space-between' },
  label: { ...type.subhead, fontFamily: type.headline.fontFamily, color: c.text },
  optional: { ...type.footnote, color: c.textTertiary },
  input: {
    ...type.body,
    minHeight: 54,
    borderWidth: 1.5,
    borderColor: 'transparent',
    borderRadius: radius.card,
    paddingHorizontal: space.lg,
    backgroundColor: c.field,
    color: c.text,
  },
  inputMultiline: { minHeight: 120, paddingTop: space.md, paddingBottom: space.md, textAlignVertical: 'top' },
  inputFocused: { borderColor: c.accent, backgroundColor: c.card },
  inputWithEye: { paddingRight: 52 },
  eye: { position: 'absolute', right: space.lg, top: 40, height: 30, justifyContent: 'center' },
  inputError: { borderColor: c.danger },
  fieldError: { ...type.footnote, color: c.danger },
  hint: { ...type.footnote, color: c.textSecondary },

  search: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: space.sm,
    minHeight: 48,
    borderRadius: radius.full,
    paddingHorizontal: space.lg,
    backgroundColor: c.field,
    borderWidth: 1.5,
    borderColor: 'transparent',
  },
  searchInput: { ...type.body, flex: 1, color: c.text, paddingVertical: space.sm },
  clear: {
    width: 18,
    height: 18,
    borderRadius: 9,
    backgroundColor: c.textTertiary,
    alignItems: 'center',
    justifyContent: 'center',
  },

  errorBox: {
    flexDirection: 'row',
    gap: space.sm,
    alignItems: 'flex-start',
    padding: space.md,
    borderRadius: radius.card,
    backgroundColor: c.dangerSoft,
  },
  errorText: { ...type.subhead, color: c.danger, flex: 1 },
  note: { flexDirection: 'row', gap: space.md, padding: space.lg, borderRadius: radius.card, backgroundColor: c.accentSoft },
  noteTitle: { ...type.headline, fontSize: 15, color: c.text, marginBottom: 2 },
  noteText: { ...type.subhead, color: c.textSecondary },

  card: {
    backgroundColor: c.card,
    borderRadius: radius.md,
    padding: space.lg,
    gap: space.sm,
    borderWidth: 1,
    borderColor: c.border,
  },

  section: { gap: space.xs },
  sectionTitle: { paddingHorizontal: space.xs },
  sectionBody: { backgroundColor: c.card, borderRadius: radius.md, borderWidth: 1, borderColor: c.border, overflow: 'hidden' },
  sectionFooter: { ...type.footnote, color: c.textSecondary, paddingHorizontal: space.xs, marginTop: space.xs },
  separator: { height: 1, backgroundColor: c.border, marginLeft: 64 },
  row: { flexDirection: 'row', alignItems: 'center', gap: space.md, minHeight: 56, paddingHorizontal: space.lg, paddingVertical: space.md },
  rowPressed: { backgroundColor: c.accentSoft },
  rowIcon: { width: 34, height: 34, borderRadius: radius.full, alignItems: 'center', justifyContent: 'center' },
  rowTitle: { ...type.callout, fontFamily: type.headline.fontFamily, color: c.text },
  rowSubtitle: { ...type.footnote, color: c.textSecondary, marginTop: 2 },
  rowValue: { ...type.subhead, color: c.textSecondary, maxWidth: '50%', textAlign: 'right' },

  pill: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    alignSelf: 'flex-start',
    borderRadius: radius.full,
    paddingHorizontal: 10,
    paddingVertical: 4,
  },
  pillDot: { width: 6, height: 6, borderRadius: 3 },
  pillText: { ...type.caption, fontFamily: type.headline.fontFamily },

  choicesScroll: { flexGrow: 0, marginHorizontal: -space.lg },
  choices: { gap: space.sm, paddingVertical: space.xxs, paddingHorizontal: space.lg },
  choice: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    borderRadius: radius.full,
    paddingHorizontal: space.lg,
    minHeight: 38,
    backgroundColor: c.field,
  },
  choiceOn: { backgroundColor: c.selected },
  choiceText: { ...type.subhead, fontFamily: type.headline.fontFamily, color: c.textSecondary },
  choiceTextOn: { color: c.onSelected },

  segmented: {
    flexDirection: 'row',
    padding: 4,
    borderRadius: radius.full,
    backgroundColor: c.field,
  },
  segmentThumb: {
    position: 'absolute',
    top: 4,
    bottom: 4,
    left: 4,
    borderRadius: radius.full,
    backgroundColor: c.card,
    shadowColor: '#08090C',
    shadowOpacity: 0.08,
    shadowRadius: 6,
    shadowOffset: { width: 0, height: 2 },
    elevation: 2,
  },
  segment: { flex: 1, minHeight: 40, alignItems: 'center', justifyContent: 'center' },
  segmentText: { ...type.subhead, fontFamily: type.headline.fontFamily, color: c.textSecondary },
  segmentTextOn: { color: c.text },

  loading: { flex: 1, alignItems: 'center', justifyContent: 'center', padding: space.xxl, backgroundColor: c.background },
  skeletonList: { gap: space.lg },
  skeletonRow: { flexDirection: 'row', gap: space.md, alignItems: 'center' },
  skeletonThumb: { width: 60, height: 60, borderRadius: radius.card, backgroundColor: c.field },
  skeletonLine: { height: 12, borderRadius: 6, backgroundColor: c.field, marginVertical: 4 },
  skeletonGrid: { flexDirection: 'row', flexWrap: 'wrap', gap: space.md },
  skeletonTile: { width: '47.5%', gap: space.xs },
  skeletonPhoto: { width: '100%', aspectRatio: 1, borderRadius: radius.md, backgroundColor: c.field, marginBottom: space.xs },

  empty: { alignItems: 'center', gap: space.md, paddingVertical: space.xl, paddingHorizontal: space.md },
  emptyImage: { width: 168, height: 168, borderRadius: radius.tile, marginBottom: space.sm },
  emptyIcon: { width: 72, height: 72, borderRadius: radius.full, backgroundColor: c.accentSoft, alignItems: 'center', justifyContent: 'center' },
  emptyTitle: { ...type.title2, color: c.text, textAlign: 'center' },
  emptyAction: { alignSelf: 'stretch', marginTop: space.sm, gap: space.sm },
}));
