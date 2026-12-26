import { useEffect } from "react";
import { View, type StyleProp, type ViewStyle } from "react-native";
import Animated, { useAnimatedStyle, useSharedValue, withRepeat, withSequence, withTiming } from "react-native-reanimated";

import { useAppColorScheme } from "@/lib/theme";

/** Subtle breathing skeleton placeholder for loading songs, albums, search results and lyrics. */
export function Skeleton({
  width,
  height,
  radius = 12,
  style,
}: {
  width: number | `${number}%`;
  height: number;
  radius?: number;
  style?: StyleProp<ViewStyle>;
}) {
  const dark = useAppColorScheme() === "dark";
  const opacity = useSharedValue(0.45);
  useEffect(() => {
    opacity.value = withRepeat(
      withSequence(withTiming(0.85, { duration: 750 }), withTiming(0.42, { duration: 750 })),
      -1,
      true,
    );
  }, [opacity]);
  const anim = useAnimatedStyle(() => ({ opacity: opacity.value }));
  return (
    <Animated.View
      style={[
        {
          width,
          height,
          borderRadius: radius,
          backgroundColor: dark ? "#242429" : "#e8e8ee",
        },
        anim,
        style,
      ]}
    />
  );
}

export function TrackListSkeleton({ rows = 5 }: { rows?: number }) {
  return (
    <View className="gap-item px-margin py-stack">
      {Array.from({ length: rows }).map((_, i) => (
        <View key={i} className="min-h-[60px] flex-row items-center gap-item">
          <Skeleton width={52} height={52} radius={10} />
          <View className="flex-1 gap-[8px]">
            <Skeleton width={i % 2 === 0 ? "68%" : "52%"} height={16} radius={6} />
            <Skeleton width={i % 2 === 0 ? "42%" : "36%"} height={13} radius={6} />
          </View>
          <Skeleton width={24} height={24} radius={12} />
        </View>
      ))}
    </View>
  );
}
