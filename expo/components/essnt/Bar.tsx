import { useState } from "react";
import { View, type ColorValue, type GestureResponderEvent } from "react-native";

/** A thick track that follows the finger: progress and volume. `value` and `onChange` are 0 to 1. */
export function Bar({ value, onChange, fill, track, label, height = 7 }: { value: number; onChange: (v: number) => void; fill: ColorValue; track: ColorValue; label: string; height?: number }) {
  const [width, setWidth] = useState(1);
  const [held, setHeld] = useState(false);
  const move = (e: GestureResponderEvent) => onChange(Math.min(1, Math.max(0, e.nativeEvent.locationX / width)));
  return (
    <View
      accessibilityRole="adjustable"
      accessibilityLabel={label}
      accessibilityValue={{ min: 0, max: 100, now: Math.round(value * 100) }}
      onLayout={(e) => setWidth(e.nativeEvent.layout.width)}
      onStartShouldSetResponder={() => true}
      onMoveShouldSetResponder={() => true}
      onResponderGrant={(e) => {
        setHeld(true);
        move(e);
      }}
      onResponderMove={move}
      onResponderRelease={() => setHeld(false)}
      onResponderTerminate={() => setHeld(false)}
      style={{ height: 32, justifyContent: "center" }}
    >
      <View pointerEvents="none" style={{ height: held ? height + 4 : height, borderRadius: 6, backgroundColor: track, overflow: "hidden" }}>
        <View style={{ width: `${Math.min(100, Math.max(0, value * 100))}%`, height: "100%", backgroundColor: fill }} />
      </View>
    </View>
  );
}
