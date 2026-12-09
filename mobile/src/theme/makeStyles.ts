// StyleSheet.create once per colour scheme, not on every render.
//
//   const useStyles = makeStyles((c) => ({ box: { backgroundColor: c.card } }));
//   function Thing() { const s = useStyles(); return <View style={s.box} />; }

import { StyleSheet, type ImageStyle, type TextStyle, type ViewStyle } from 'react-native';
import { useColours, type Colours } from './index';

type NamedStyles<T> = { [P in keyof T]: ViewStyle | TextStyle | ImageStyle };

export function makeStyles<T extends NamedStyles<T>>(build: (c: Colours) => T | NamedStyles<T>) {
  const cache = new Map<string, T>();
  return function useStyles(): T {
    const c = useColours();
    let styles = cache.get(c.scheme);
    if (!styles) {
      styles = StyleSheet.create(build(c) as T);
      cache.set(c.scheme, styles);
    }
    return styles;
  };
}
