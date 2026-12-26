// The four places of the app, shared by the phone tab bar and Quick view's.
export const tabs = [
  { name: "index", title: "Inicio", sf: { default: "house", selected: "house.fill" }, md: "home" },
  { name: "explore", title: "Explorar", sf: { default: "square.grid.2x2", selected: "square.grid.2x2.fill" }, md: "grid_view" },
  { name: "library", title: "Biblioteca", sf: { default: "square.stack", selected: "square.stack.fill" }, md: "library_music" },
  { name: "profile", title: "Perfil", sf: { default: "person.crop.circle", selected: "person.crop.circle.fill" }, md: "account_circle" },
] as const;
