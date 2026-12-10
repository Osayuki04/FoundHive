// A still halftone pattern: a grid of dots that grow towards one corner, like the "Halftone"
// colour references in mobile/mobiledesign. Plain Views, no images, no animation.

import { View } from 'react-native';
import { useColours } from '@/theme';

type Props = { size: number; columns?: number };

export function Halftone({ size, columns = 14 }: Props) {
  const c = useColours();
  const cell = size / columns;
  const dots = [];
  for (let row = 0; row < columns; row++) {
    for (let col = 0; col < columns; col++) {
      // Distance from the top-right corner, 0 (near) to 1 (far): near dots are big, far ones small.
      const far = Math.min(1, Math.hypot(columns - 1 - col, row) / (columns * 1.1));
      const dot = cell * (0.85 - far * 0.75);
      if (dot < 1) {
        continue;
      }
      dots.push(
        <View
          key={`${row}-${col}`}
          style={{
            position: 'absolute',
            left: col * cell + (cell - dot) / 2,
            top: row * cell + (cell - dot) / 2,
            width: dot,
            height: dot,
            borderRadius: dot / 2,
            backgroundColor: far < 0.35 ? c.accent : far < 0.6 ? c.primary : c.highlight,
            opacity: 1 - far * 0.5,
          }}
        />,
      );
    }
  }
  return (
    <View style={{ width: size, height: size }} accessibilityElementsHidden importantForAccessibility="no-hide-descendants">
      {dots}
    </View>
  );
}
