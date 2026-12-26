import type { ColorValue } from "react-native";
import Svg, { Path } from "react-native-svg";

import { useThemeColors } from "@/lib/theme";

// One wave of the mark: a ribbon with pointed ends, swelling upward then dipping, slanted like the ESSENT lines.
const wave = "M0 97 C60 40 150 -5 230 5 C300 14 360 50 435 28 C395 85 350 115 300 110 C230 103 190 65 110 72 C70 75 30 85 0 97 Z";

/** The ESSNT MUSIC mark: three parallel slanted waves. */
export function Logo({ size = 44, color }: { size?: number; color?: ColorValue }) {
  const c = useThemeColors();
  return (
    <Svg width={size * 1.52} height={size} viewBox="-222 -4 660 358" accessibilityLabel="ESSNT MUSIC">
      {[0, 1, 2].map((i) => (
        <Path key={i} d={wave} fill={color ?? c.foreground} transform={`translate(${-110 * i} ${118 * i})`} />
      ))}
    </Svg>
  );
}
