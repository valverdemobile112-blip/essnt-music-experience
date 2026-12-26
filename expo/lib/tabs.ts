// The five main tabs of ESSNT MUSIC 2.0, shared by native and web floating tab bars.
export const tabs = [
  { name: "index", title: "Inicio", sf: { default: "house", selected: "house.fill" }, md: "home" },
  { name: "explore", title: "Explorar", sf: { default: "square.grid.2x2", selected: "square.grid.2x2.fill" }, md: "grid_view" },
  { name: "radio", title: "Radio", sf: { default: "dot.radiowaves.left.and.right", selected: "dot.radiowaves.left.and.right" }, md: "radio" },
  { name: "library", title: "Biblioteca", sf: { default: "square.stack", selected: "square.stack.fill" }, md: "library_music" },
  { name: "search", title: "Buscar", sf: { default: "magnifyingglass", selected: "magnifyingglass" }, md: "search" },
] as const;
