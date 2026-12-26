// ESSNT MUSIC 2.0 Settings: 14 organized blocks + separate official Updater entry.
// Every existing setting key used by the app (apariencia.tema, apariencia.fondo, apariencia.portadaAnimada,
// calidad.wifi, audio.continua, privacidad.privada, accesibilidad.tamanoLetra) is preserved verbatim.
export type SettingItem =
  | { key: string; type: "toggle"; label: string; detail?: string; default: boolean }
  | { key: string; type: "choice"; label: string; detail?: string; default: string; options: { value: string; label: string; detail?: string }[] }
  | { key: string; type: "info"; label: string; value: string; badge?: string }
  | { key: string; type: "pending"; label: string; detail: string }
  | { key: string; type: "link"; label: string; detail?: string; href: string }
  | {
      key: string;
      type: "action";
      label: string;
      detail?: string;
      action: "signOut" | "clearHistory" | "clearSample" | "clearCache" | "deleteAccount" | "connectYoutube" | "disconnectYoutube" | "openAccountSwitcher" | "scanLocal";
      destructive?: boolean;
    };

export type SettingSection = {
  id: string;
  block: number;
  title: string;
  icon: string;
  summary: string;
  description: string;
  groups: { title?: string; footer?: string; items: SettingItem[] }[];
};

const quality = [
  { value: "auto", label: "Automática", detail: "Se ajusta a tu conexión" },
  { value: "low", label: "Baja", detail: "Ahorra datos (96 kbps)" },
  { value: "normal", label: "Normal", detail: "Equilibrio diario (160 kbps)" },
  { value: "high", label: "Alta", detail: "Mayor nitidez (320 kbps)" },
  { value: "lossless", label: "Sin pérdida", detail: "Requiere catálogo compatible" },
];

export const sections: SettingSection[] = [
  {
    id: "cuenta",
    block: 1,
    title: "Cuenta e integraciones",
    icon: "person.circle",
    summary: "Perfil, sesiones y YouTube",
    description: "Gestiona tu cuenta de ESSNT, seguridad, sesiones activas y servicios externos conectados.",
    groups: [
      {
        title: "Información personal",
        items: [
          { key: "perfil", type: "link", label: "Ver mi perfil", detail: "Nombre, identificador y foto", href: "/profile" },
          { key: "plan", type: "info", label: "Plan actual", value: "ESSNT" },
          { key: "correo", type: "info", label: "Correo electrónico", value: "No iniciado" },
          { key: "cambiarCuenta", type: "action", label: "Administrar y cambiar cuentas", action: "openAccountSwitcher" },
        ],
      },
      {
        title: "Seguridad y sesiones",
        items: [
          { key: "contrasena", type: "pending", label: "Cambiar contraseña", detail: "Disponible al iniciar sesión con cuenta real en Supabase" },
          { key: "sesiones", type: "info", label: "Sesión activa", value: "Este teléfono" },
          { key: "dispositivos", type: "link", label: "Dispositivos conectados", href: "/settings/dispositivos" },
        ],
      },
      {
        title: "Integraciones externas",
        footer: "Conecta tu cuenta de YouTube mediante Google OAuth para leer tus playlists personales de forma segura. Las credenciales se mantienen solo en el servidor.",
        items: [
          { key: "ytEstado", type: "info", label: "YouTube Music / Playlists", value: "Sin conectar" },
          { key: "ytConectar", type: "action", label: "Conectar cuenta de YouTube", action: "connectYoutube" },
          { key: "ytDesconectar", type: "action", label: "Desconectar YouTube", action: "disconnectYoutube", destructive: true },
        ],
      },
      {
        title: "Sesión y datos",
        items: [
          { key: "muestra", type: "action", label: "Borrar datos de ejemplo", action: "clearSample", destructive: true },
          { key: "salir", type: "action", label: "Cerrar sesión", action: "signOut" },
          { key: "eliminar", type: "action", label: "Eliminar cuenta", action: "deleteAccount", destructive: true },
        ],
      },
    ],
  },
  {
    id: "reproduccion",
    block: 2,
    title: "Reproducción",
    icon: "play.circle",
    summary: "Cola, reproducción continua y controles",
    description: "Controla cómo suena tu música, el comportamiento del reproductor y las transiciones.",
    groups: [
      {
        title: "Comportamiento",
        items: [
          { key: "autoplay", type: "toggle", label: "Reproducción automática", detail: "Empieza a sonar al abrir una lista", default: true },
          { key: "continua", type: "toggle", label: "Reproducción continua", detail: "Sigue con música similar al terminar la cola", default: true },
          { key: "sinPausas", type: "toggle", label: "Reproducción sin pausas", default: true },
          { key: "crossfade", type: "choice", label: "Fundido entre canciones", default: "0", options: [{ value: "0", label: "Desactivado" }, { value: "3", label: "3 segundos" }, { value: "6", label: "6 segundos" }, { value: "12", label: "12 segundos" }] },
          { key: "velocidadDefecto", type: "choice", label: "Velocidad predeterminada", default: "1", options: [{ value: "0.75", label: "0.75x" }, { value: "1", label: "1.0x (Normal)" }, { value: "1.25", label: "1.25x" }, { value: "1.5", label: "1.5x" }, { value: "2", label: "2.0x" }] },
        ],
      },
      {
        title: "Segundo plano y sistema",
        footer: "La reproducción nativa en segundo plano y los controles en pantalla bloqueada se sincronizan cuando hay un motor de audio con licencia activo.",
        items: [
          { key: "segundoPlano", type: "toggle", label: "Reproducción en segundo plano", default: true },
          { key: "pantallaBloqueada", type: "toggle", label: "Controles en pantalla bloqueada", default: true },
          { key: "guardarHistorial", type: "toggle", label: "Guardar canciones reproducidas", default: true },
        ],
      },
    ],
  },
  {
    id: "calidad",
    block: 3,
    title: "Calidad de audio",
    icon: "waveform",
    summary: "Wi-Fi, datos móviles y ecualizador",
    description: "Ajusta la fidelidad del sonido, fuentes de audio y normalización.",
    groups: [
      {
        title: "Transmisión",
        items: [
          { key: "directa", type: "toggle", label: "Transmisión directa desde la fuente", detail: "Reduce recodificación cuando sea compatible", default: false },
          { key: "wifi", type: "choice", label: "Con Wi-Fi", default: "high", options: quality },
          { key: "datos", type: "choice", label: "Con datos móviles", default: "auto", options: quality },
          { key: "descarga", type: "choice", label: "Calidad de descargas", default: "high", options: quality.slice(1) },
        ],
      },
      {
        title: "Procesamiento",
        footer: "Dolby Atmos y audio espacial solo se habilitan cuando el hardware del dispositivo y la fuente lo soportan.",
        items: [
          { key: "normalizar", type: "toggle", label: "Normalizar volumen", detail: "Mismo nivel entre distintas canciones", default: true },
          { key: "ecualizador", type: "choice", label: "Ecualizador", default: "flat", options: [{ value: "flat", label: "Plano" }, { value: "bass", label: "Graves profundos" }, { value: "vocal", label: "Voces claras" }, { value: "acoustic", label: "Acústico" }, { value: "club", label: "Club / Electrónica" }] },
          { key: "prioridadFuente", type: "choice", label: "Prioridad de fuentes", default: "auto", options: [{ value: "auto", label: "Automática" }, { value: "essnt", label: "Catálogo ESSNT" }, { value: "youtube", label: "YouTube conectado" }, { value: "local", label: "Música local" }] },
          { key: "atmos", type: "pending", label: "Dolby Atmos", detail: "Este dispositivo o fuente no admite Atmos actualmente; se reproducirá en estéreo." },
        ],
      },
    ],
  },
  {
    id: "apariencia",
    block: 4,
    title: "Apariencia",
    icon: "circle.lefthalf.filled",
    summary: "Tema, Liquid Glass y animaciones",
    description: "Personaliza la estética pura, transparencias Liquid Glass, acento y movimiento.",
    groups: [
      {
        title: "Tema y color",
        items: [
          { key: "tema", type: "choice", label: "Tema", default: "system", options: [{ value: "system", label: "Automático", detail: "Sigue al sistema" }, { value: "light", label: "Claro (Blanco puro)" }, { value: "dark", label: "Oscuro (Negro profundo)" }] },
          { key: "acento", type: "choice", label: "Color de acento", default: "graphite", options: [{ value: "graphite", label: "ESSNT Monocromo", detail: "Negro / Blanco perlado" }, { value: "indigo", label: "Replay Índigo", detail: "Azul eléctrico" }, { value: "cobalt", label: "Cobalto", detail: "Azul profundo" }, { value: "crimson", label: "Carmesí", detail: "Rojo editorial" }] },
          { key: "tarjetas", type: "choice", label: "Estilo de tarjetas", default: "glass", options: [{ value: "glass", label: "Liquid Glass" }, { value: "minimal", label: "Minimalista plano" }, { value: "elevated", label: "Con relieve suave" }] },
        ],
      },
      {
        title: "Liquid Glass",
        items: [
          { key: "desenfoque", type: "choice", label: "Intensidad de desenfoque", default: "high", options: [{ value: "low", label: "Sutil" }, { value: "medium", label: "Equilibrada" }, { value: "high", label: "Avanzada" }] },
          { key: "transparencia", type: "choice", label: "Transparencia del cristal", default: "balanced", options: [{ value: "clear", label: "Cristal claro" }, { value: "balanced", label: "Equilibrada" }, { value: "frosted", label: "Esmerilada (alta legibilidad)" }] },
        ],
      },
      {
        title: "Reproductor e interfaz",
        items: [
          { key: "fondo", type: "toggle", label: "Fondo dinámico con el color de la portada", default: true },
          { key: "portadaAnimada", type: "toggle", label: "Portada inmersiva animada al reproducir", default: true },
          { key: "animaciones", type: "toggle", label: "Animaciones y transiciones fluidas", default: true },
          { key: "escala", type: "choice", label: "Tamaño de interfaz", default: "normal", options: [{ value: "compact", label: "Compacta" }, { value: "normal", label: "Estándar" }, { value: "comfortable", label: "Amplia" }] },
        ],
      },
    ],
  },
  {
    id: "notificaciones",
    block: 5,
    title: "Notificaciones",
    icon: "bell",
    summary: "Lanzamientos, actualizaciones y avisos",
    description: "Elige qué avisos musicales y del sistema quieres recibir.",
    groups: [
      {
        title: "Alertas musicales",
        footer: "Las notificaciones push se activan al iniciar sesión con tu cuenta en el servidor.",
        items: [
          { key: "generales", type: "toggle", label: "Notificaciones generales", default: true },
          { key: "lanzamientos", type: "toggle", label: "Nuevos lanzamientos", default: true },
          { key: "artistas", type: "toggle", label: "Artistas favoritos", default: true },
          { key: "albumes", type: "toggle", label: "Nuevos álbumes y sencillos", default: true },
          { key: "recomendaciones", type: "toggle", label: "Recomendaciones personalizadas", default: false },
          { key: "playlists", type: "toggle", label: "Actividad de playlists", default: true },
        ],
      },
      {
        title: "Aplicación",
        items: [
          { key: "actualizaciones", type: "toggle", label: "Actualizaciones oficiales de ESSNT", default: true },
          { key: "avisosRepro", type: "toggle", label: "Avisos de reproducción", default: true },
        ],
      },
    ],
  },
  {
    id: "privacidad",
    block: 6,
    title: "Privacidad y seguridad",
    icon: "lock",
    summary: "Perfil, historial y permisos",
    description: "Controla la visibilidad de tu actividad musical y tus datos personales.",
    groups: [
      {
        title: "Visibilidad",
        items: [
          { key: "perfil", type: "choice", label: "Quién ve mi perfil", default: "public", options: [{ value: "public", label: "Todos" }, { value: "followers", label: "Solo seguidores" }, { value: "private", label: "Privado" }] },
          { key: "actividad", type: "toggle", label: "Mostrar actividad de escucha", default: true },
          { key: "historialVisible", type: "toggle", label: "Historial visible en perfil", default: true },
          { key: "privada", type: "toggle", label: "Sesión privada", detail: "No guarda historial mientras esté activa", default: false },
        ],
      },
      {
        title: "Datos y protección",
        items: [
          { key: "borrarHistorial", type: "action", label: "Borrar historial de reproducción", action: "clearHistory", destructive: true },
          { key: "remotas", type: "pending", label: "Cerrar sesiones remotas", detail: "Disponible al sincronizar sesiones con el servidor" },
        ],
      },
    ],
  },
  {
    id: "descargas",
    block: 7,
    title: "Descargas",
    icon: "arrow.down.circle",
    summary: "Sin conexión y límites de espacio",
    description: "Configura cómo se descargarán tus canciones cuando el catálogo offline esté conectado.",
    groups: [
      {
        footer: "Las descargas requieren un catálogo con licencia conectado.",
        items: [
          { key: "soloWifi", type: "toggle", label: "Descargar solo con Wi-Fi", default: true },
          { key: "auto", type: "toggle", label: "Descargas automáticas de favoritas", default: false },
          { key: "limite", type: "choice", label: "Límite de espacio", default: "5", options: [{ value: "1", label: "1 GB" }, { value: "5", label: "5 GB" }, { value: "10", label: "10 GB" }, { value: "0", label: "Sin límite" }] },
          { key: "ubicacion", type: "info", label: "Ubicación", value: "Almacenamiento interno" },
          { key: "ver", type: "link", label: "Administrar descargas", href: "/downloads" },
        ],
      },
    ],
  },
  {
    id: "local",
    block: 8,
    title: "Música local",
    icon: "folder",
    summary: "Archivos y carpetas del dispositivo",
    description: "Gestiona la música guardada en tu Android respetando los permisos de almacenamiento.",
    groups: [
      {
        items: [
          { key: "escanear", type: "action", label: "Escanear archivos de audio", action: "scanLocal" },
          { key: "carpetas", type: "info", label: "Formatos compatibles", value: "MP3, M4A, FLAC, WAV, OGG" },
          { key: "metadatos", type: "toggle", label: "Leer metadatos y portadas integradas", default: true },
          { key: "verLocal", type: "link", label: "Ver música local", href: "/downloads?kind=local" },
        ],
      },
    ],
  },
  {
    id: "almacenamiento",
    block: 9,
    title: "Almacenamiento",
    icon: "internaldrive",
    summary: "Caché, temporales y limpieza",
    description: "Consulta el espacio ocupado por la caché de búsqueda, letras y datos locales.",
    groups: [
      {
        items: [
          { key: "cacheInfo", type: "info", label: "Caché de API (búsquedas y letras)", value: "Calculando…" },
          { key: "descargasInfo", type: "info", label: "Descargas offline", value: "0 MB" },
          { key: "localInfo", type: "info", label: "Música local indexada", value: "0 archivos" },
        ],
      },
      {
        footer: "Limpiar la caché no borra tus playlists, favoritos ni tu cuenta.",
        items: [
          { key: "limpiarCache", type: "action", label: "Limpiar caché temporal", action: "clearCache", destructive: true },
        ],
      },
    ],
  },
  {
    id: "contenido",
    block: 10,
    title: "Contenido y preferencias",
    icon: "sparkles",
    summary: "Gustos, explícito y recomendaciones",
    description: "Afina el algoritmo de recomendación y tus preferencias editoriales.",
    groups: [
      {
        items: [
          { key: "explicito", type: "toggle", label: "Permitir contenido explícito", default: true },
          { key: "algoritmo", type: "toggle", label: "Personalizar recomendaciones según historial", default: true },
          { key: "idiomaContenido", type: "choice", label: "Idioma preferido del contenido", default: "es", options: [{ value: "es", label: "Español y global" }, { value: "en", label: "Inglés" }, { value: "all", label: "Todos los idiomas" }] },
          { key: "editorial", type: "toggle", label: "Mostrar selecciones editoriales", default: true },
        ],
      },
    ],
  },
  {
    id: "idioma",
    block: 11,
    title: "Idioma y región",
    icon: "globe",
    summary: "Idioma de la app y formato regional",
    description: "Configura idioma, región y presentación de fechas.",
    groups: [
      {
        items: [
          { key: "idiomaApp", type: "choice", label: "Idioma de la aplicación", default: "es", options: [{ value: "es", label: "Español" }, { value: "en", label: "English" }, { value: "pt", label: "Português" }] },
          { key: "region", type: "choice", label: "Región", default: "UY", options: [{ value: "UY", label: "Uruguay" }, { value: "AR", label: "Argentina" }, { value: "ES", label: "España" }, { value: "MX", label: "México" }, { value: "US", label: "Estados Unidos" }] },
          { key: "fecha", type: "choice", label: "Formato de fecha", default: "dmy", options: [{ value: "dmy", label: "DD/MM/AAAA" }, { value: "mdy", label: "MM/DD/AAAA" }, { value: "iso", label: "AAAA-MM-DD" }] },
        ],
      },
    ],
  },
  {
    id: "accesibilidad",
    block: 12,
    title: "Accesibilidad",
    icon: "figure.walk",
    summary: "Texto, contraste y respuesta háptica",
    description: "Adapta ESSNT MUSIC para una lectura y navegación más cómodas.",
    groups: [
      {
        items: [
          { key: "haptica", type: "toggle", label: "Respuesta háptica", default: true },
          { key: "contraste", type: "toggle", label: "Aumentar contraste en reproductor", default: false },
          { key: "reducirAnim", type: "toggle", label: "Reducir animaciones", default: false },
          { key: "tamanoLetra", type: "choice", label: "Tamaño de la letra de canciones", default: "m", options: [{ value: "s", label: "Pequeña" }, { value: "m", label: "Mediana" }, { value: "l", label: "Grande" }] },
          { key: "areasTactiles", type: "toggle", label: "Áreas táctiles ampliadas", default: false },
        ],
      },
    ],
  },
  {
    id: "dispositivos",
    block: 13,
    title: "Conexiones y dispositivos",
    icon: "iphone",
    summary: "Salida de audio y estado de servicios",
    description: "Consulta qué dispositivos y servicios externos están realmente disponibles.",
    groups: [
      {
        title: "Dispositivo actual",
        items: [
          { key: "este", type: "info", label: "Este dispositivo", value: "Activo" },
          { key: "recordar", type: "toggle", label: "Recordar el último dispositivo", default: true },
        ],
      },
      {
        title: "Integraciones externas",
        items: [
          { key: "cast", type: "pending", label: "AirPlay y Google Cast", detail: "Requiere integración nativa adicional no habilitada en esta compilación" },
          { key: "wear", type: "pending", label: "Wear OS / Reloj", detail: "Sin reloj vinculado" },
        ],
      },
    ],
  },
  {
    id: "informacion",
    block: 14,
    title: "Información y soporte",
    icon: "info.circle",
    summary: "Ayuda, privacidad, licencias y versión",
    description: "Documentación legal, soporte y detalles técnicos de ESSNT MUSIC 2.0.",
    groups: [
      {
        title: "Ayuda",
        items: [
          { key: "faq", type: "info", label: "Centro de ayuda y preguntas", value: "essnt.music/ayuda" },
          { key: "soporte", type: "info", label: "Soporte técnico", value: "soporte@essnt.music" },
        ],
      },
      {
        title: "Legal y versión",
        items: [
          { key: "privacidad", type: "info", label: "Política de privacidad", value: "Local + Supabase" },
          { key: "terminos", type: "info", label: "Términos y licencias", value: "Open Source" },
          { key: "version", type: "info", label: "Versión de la aplicación", value: "2.0.0 (Build 2)" },
        ],
      },
    ],
  },
];

// Keep compatibility alias for code referencing audio section settings.
export const AUDIO_COMPAT_SECTION = "audio";

export const getSection = (id: string | undefined) => {
  if (id === "audio") return sections.find((s) => s.id === "reproduccion");
  return sections.find((s) => s.id === id);
};

export function getItem(sectionId: string | undefined, key: string | undefined) {
  return getSection(sectionId)?.groups.flatMap((g) => g.items).find((i) => i.key === key);
}

export const settingId = (sectionId: string, key: string) => `${sectionId}.${key}`;
