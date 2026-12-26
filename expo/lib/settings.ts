// Every settings section, its rows and their defaults. Screens under app/settings render from this list.
export type SettingItem =
  | { key: string; type: "toggle"; label: string; detail?: string; default: boolean }
  | { key: string; type: "choice"; label: string; detail?: string; default: string; options: { value: string; label: string; detail?: string }[] }
  | { key: string; type: "info"; label: string; value: string }
  | { key: string; type: "pending"; label: string; detail: string }
  | { key: string; type: "link"; label: string; detail?: string; href: string }
  | { key: string; type: "action"; label: string; action: "signOut" | "clearHistory" | "clearSample" | "deleteAccount"; destructive?: boolean };

export type SettingSection = { id: string; title: string; icon: string; summary: string; groups: { title?: string; footer?: string; items: SettingItem[] }[] };

const quality = [
  { value: "auto", label: "Automática", detail: "Se ajusta a tu conexión" },
  { value: "low", label: "Baja", detail: "Ahorra datos" },
  { value: "normal", label: "Normal" },
  { value: "high", label: "Alta" },
  { value: "lossless", label: "Sin pérdida", detail: "Requiere catálogo compatible" },
];

export const sections: SettingSection[] = [
  {
    id: "apariencia", title: "Apariencia", icon: "circle.lefthalf.filled", summary: "Tema claro y oscuro",
    groups: [
      { items: [{ key: "tema", type: "choice", label: "Tema", default: "system", options: [{ value: "system", label: "Automático", detail: "Sigue al teléfono" }, { value: "light", label: "Claro" }, { value: "dark", label: "Oscuro" }] }] },
      { title: "Reproductor", items: [
        { key: "fondo", type: "toggle", label: "Fondo con el color de la portada", default: true },
        { key: "portadaAnimada", type: "toggle", label: "Portada que respira al reproducir", default: true },
      ] },
    ],
  },
  {
    id: "calidad", title: "Calidad de reproducción", icon: "waveform", summary: "Wi-Fi, datos móviles y descargas",
    groups: [
      { title: "Streaming", items: [
        { key: "wifi", type: "choice", label: "Con Wi-Fi", default: "high", options: quality },
        { key: "datos", type: "choice", label: "Con datos móviles", default: "auto", options: quality },
      ] },
      { title: "Descargas", footer: "La calidad se aplicará cuando el catálogo con licencia esté conectado.", items: [
        { key: "descarga", type: "choice", label: "Calidad de descarga", default: "normal", options: quality.slice(1) },
      ] },
    ],
  },
  {
    id: "audio", title: "Audio", icon: "slider.horizontal.3", summary: "Ecualizador, transiciones y volumen",
    groups: [
      { items: [
        { key: "ecualizador", type: "choice", label: "Ecualizador", default: "flat", options: [{ value: "flat", label: "Plano" }, { value: "bass", label: "Más graves" }, { value: "vocal", label: "Voces" }, { value: "acoustic", label: "Acústico" }, { value: "club", label: "Club" }] },
        { key: "crossfade", type: "choice", label: "Transición entre canciones", default: "0", options: [{ value: "0", label: "Sin transición" }, { value: "3", label: "3 segundos" }, { value: "6", label: "6 segundos" }, { value: "12", label: "12 segundos" }] },
      ] },
      { items: [
        { key: "normalizar", type: "toggle", label: "Normalizar volumen", detail: "Mismo nivel para todas las canciones", default: true },
        { key: "sinPausas", type: "toggle", label: "Reproducción sin pausas", default: true },
        { key: "continua", type: "toggle", label: "Reproducción continua", detail: "Sigue con música parecida al terminar la cola", default: true },
      ] },
    ],
  },
  {
    id: "descargas", title: "Descargas", icon: "arrow.down.circle", summary: "Música sin conexión y almacenamiento",
    groups: [
      { footer: "Las descargas se activan cuando haya un catálogo con licencia conectado.", items: [
        { key: "soloWifi", type: "toggle", label: "Descargar solo con Wi-Fi", default: true },
        { key: "auto", type: "toggle", label: "Descargar lo que guardo", default: false },
        { key: "limite", type: "choice", label: "Límite de almacenamiento", default: "5", options: [{ value: "1", label: "1 GB" }, { value: "5", label: "5 GB" }, { value: "10", label: "10 GB" }, { value: "0", label: "Sin límite" }] },
      ] },
      { items: [
        { key: "usado", type: "info", label: "Espacio usado", value: "0 MB" },
        { key: "ver", type: "link", label: "Ver descargas", href: "/downloads" },
      ] },
    ],
  },
  {
    id: "notificaciones", title: "Notificaciones", icon: "bell", summary: "Lanzamientos, resúmenes y novedades",
    groups: [
      { footer: "Los avisos se enviarán cuando la cuenta esté conectada al servidor.", items: [
        { key: "lanzamientos", type: "toggle", label: "Lanzamientos de artistas que sigo", default: true },
        { key: "resumen", type: "toggle", label: "Resumen semanal", default: true },
        { key: "recomendaciones", type: "toggle", label: "Recomendaciones", default: false },
        { key: "frecuencia", type: "choice", label: "Frecuencia", default: "daily", options: [{ value: "now", label: "Al momento" }, { value: "daily", label: "Una vez al día" }, { value: "weekly", label: "Una vez por semana" }] },
      ] },
    ],
  },
  {
    id: "privacidad", title: "Privacidad", icon: "lock", summary: "Perfil, actividad e historial",
    groups: [
      { items: [
        { key: "perfil", type: "choice", label: "Quién ve mi perfil", default: "public", options: [{ value: "public", label: "Todos" }, { value: "followers", label: "Solo seguidores" }, { value: "private", label: "Solo yo" }] },
        { key: "actividad", type: "toggle", label: "Mostrar lo que escucho", default: true },
        { key: "privada", type: "toggle", label: "Sesión privada", detail: "No guarda historial mientras esté activa", default: false },
        { key: "explicito", type: "toggle", label: "Permitir contenido explícito", default: true },
      ] },
      { items: [{ key: "borrarHistorial", type: "action", label: "Borrar historial de reproducción", action: "clearHistory", destructive: true }] },
    ],
  },
  {
    id: "cuenta", title: "Cuenta", icon: "person.circle", summary: "Sesión, plan y datos",
    groups: [
      { items: [
        { key: "plan", type: "info", label: "Plan", value: "Demo" },
        { key: "idioma", type: "choice", label: "Idioma", default: "es", options: [{ value: "es", label: "Español" }, { value: "en", label: "English" }, { value: "pt", label: "Português" }] },
      ] },
      { footer: "Los datos de ejemplo llenan la app hasta que conectes tu cuenta real.", items: [
        { key: "muestra", type: "action", label: "Borrar datos de ejemplo", action: "clearSample", destructive: true },
        { key: "salir", type: "action", label: "Cerrar sesión", action: "signOut" },
        { key: "eliminar", type: "action", label: "Eliminar cuenta", action: "deleteAccount", destructive: true },
      ] },
    ],
  },
  {
    id: "dispositivos", title: "Dispositivos conectados", icon: "iphone", summary: "Dónde suena tu música",
    groups: [
      { title: "Este dispositivo", items: [{ key: "este", type: "info", label: "Este teléfono", value: "Activo" }] },
      { title: "Otros", items: [
        { key: "cast", type: "pending", label: "Altavoces y televisores", detail: "Disponible al conectar AirPlay y Cast" },
        { key: "auto", type: "pending", label: "Auto", detail: "Disponible con la integración de reproducción" },
      ] },
      { items: [{ key: "recordar", type: "toggle", label: "Recordar el último dispositivo", default: true }] },
    ],
  },
  {
    id: "accesibilidad", title: "Accesibilidad", icon: "figure.walk", summary: "Movimiento, texto y respuesta táctil",
    groups: [
      { items: [
        { key: "haptica", type: "toggle", label: "Respuesta háptica", default: true },
        { key: "letraGrande", type: "toggle", label: "Letras más grandes", default: false },
        { key: "contraste", type: "toggle", label: "Aumentar contraste del reproductor", default: false },
        { key: "tamanoLetra", type: "choice", label: "Tamaño de la letra de canciones", default: "m", options: [{ value: "s", label: "Pequeña" }, { value: "m", label: "Mediana" }, { value: "l", label: "Grande" }] },
      ] },
      { footer: "El tamaño del texto y la reducción de movimiento siguen los ajustes de tu teléfono." , items: [] },
    ],
  },
];

export const getSection = (id: string | undefined) => sections.find((s) => s.id === id);
export function getItem(sectionId: string | undefined, key: string | undefined) {
  return getSection(sectionId)?.groups.flatMap((g) => g.items).find((i) => i.key === key);
}
export const settingId = (sectionId: string, key: string) => `${sectionId}.${key}`;
