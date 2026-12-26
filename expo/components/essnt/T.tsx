import { Text, type TextProps } from "react-native";

import { cn } from "@/lib/utils";

import { font } from "./ink";

/** App text in Geist; `w` picks the weight (regular, medium, semibold, bold). */
export function T({ w = "r", className, style, ...props }: TextProps & { w?: keyof typeof font }) {
  return <Text className={cn("text-[17px] text-foreground", className)} style={[{ fontFamily: font[w] }, style]} {...props} />;
}
