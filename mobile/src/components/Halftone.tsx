// A still halftone pattern: a grid of dots that grow towards one corner. DESIGN.md keeps the motif
// to cyan grounds, so it is drawn in one colour that sits on cyan (navy or ink). Plain Views.

import { View, type StyleProp, type ViewStyle } from 'react-native';

type Props = {
  width: number;
  height: number;
  color: string;
  /** Size of one grid cell in points. */
  cell?: number;
  style?: StyleProp<ViewStyle>;
};

export function Halftone({ width, height, color, cell = 12, style }: Props) {
  const columns = Math.ceil(width / cell);
  const rows = Math.ceil(height / cell);
  const reach = Math.hypot(columns, rows) * 0.75;
  const dots = [];
  for (let row = 0; row < rows; row++) {
    for (let col = 0; col < columns; col++) {
      // Distance from the top-right corner, 0 (near) to 1 (far): near dots are big, far ones vanish.
      const far = Math.min(1, Math.hypot(columns - 1 - col, row) / reach);
      const dot = cell * (0.8 - far * 0.9);
      if (dot < 1.2) {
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
            backgroundColor: color,
          }}
        />,
      );
    }
  }
  return (
    <View
      style={[{ width, height, position: 'absolute', top: 0, right: 0 }, style]}
      pointerEvents="none"
      accessibilityElementsHidden
      importantForAccessibility="no-hide-descendants"
    >
      {dots}
    </View>
  );
}
