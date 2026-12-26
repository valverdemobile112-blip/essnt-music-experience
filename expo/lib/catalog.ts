// Sample catalogue: invented artists and records with generated artwork, standing in until a licensed
// catalogue is connected. Everything the screens read goes through the helpers below, so a real source
// replaces this file without touching the screens.

export type Artist = { id: string; name: string; genre: string; listeners: string; bio: string; albumId: string };
export type Album = { id: string; title: string; artistId: string; year: number; kind: "Álbum" | "Sencillo" | "EP"; cover: number; tint: string };
export type Track = { id: string; title: string; artistIds: string[]; albumId: string; duration: number; explicit?: boolean };
export type Genre = { id: string; name: string; tint: string };
export type Playlist = { id: string; title: string; description: string; owner: string; trackIds: string[]; editorial?: boolean };
export type LyricLine = { at: number; text: string };

export const avatar: number = require("../assets/covers/avatar.jpg");

export const artists: Artist[] = [
  { id: "lia", name: "Lía Morán", genre: "pop", listeners: "2,4 M", albumId: "marea", bio: "Cantautora de la costa. Escribe canciones lentas sobre el mar, la niebla y las cosas que vuelven con la marea." },
  { id: "kairo", name: "KAIRO", genre: "urbano", listeners: "8,1 M", albumId: "neon", bio: "Productor y voz del sur de la ciudad. Bajos pesados, luces de neón y estribillos que se quedan." },
  { id: "onda", name: "Onda Norte", genre: "indie", listeners: "640 K", albumId: "grafito", bio: "Trío de guitarras limpias y baterías secas, grabado casi siempre en una sola toma." },
  { id: "vento", name: "Vento", genre: "hiphop", listeners: "3,3 M", albumId: "calle", bio: "Rimas de barrio sobre bases frías. Empezó grabando en la cancha donde todavía juega." },
  { id: "sol", name: "Sol Ibarra", genre: "folk", listeners: "910 K", albumId: "ambar", bio: "Voz y guitarra del desierto. Sus discos suenan a carretera larga y atardecer." },
  { id: "novak", name: "NOVA K", genre: "electronica", listeners: "5,7 M", albumId: "vidrio", bio: "Electrónica de club con texturas de cristal. Sus sets duran hasta que amanece." },
  { id: "altos", name: "Los Altos", genre: "rock", listeners: "1,2 M", albumId: "tierra", bio: "Rock de montaña: amplificadores viejos, coros grandes y mucho frío." },
  { id: "mila", name: "Mila Duarte", genre: "rnb", listeners: "4,0 M", albumId: "rojo", bio: "R&B de terciopelo. Canta bajito y aun así llena el teatro." },
];

export const albums: Album[] = [
  { id: "marea", title: "Marea Baja", artistId: "lia", year: 2026, kind: "Álbum", cover: require("../assets/covers/marea.jpg"), tint: "#1b4650" },
  { id: "neon", title: "Neón Sur", artistId: "kairo", year: 2026, kind: "Sencillo", cover: require("../assets/covers/neon.jpg"), tint: "#7a1c4d" },
  { id: "grafito", title: "Grafito", artistId: "onda", year: 2025, kind: "Álbum", cover: require("../assets/covers/grafito.jpg"), tint: "#4b4b50" },
  { id: "calle", title: "Calle 9", artistId: "vento", year: 2026, kind: "EP", cover: require("../assets/covers/calle.jpg"), tint: "#1c3f80" },
  { id: "ambar", title: "Ámbar", artistId: "sol", year: 2024, kind: "Álbum", cover: require("../assets/covers/ambar.jpg"), tint: "#7a3a12" },
  { id: "vidrio", title: "Vidrio", artistId: "novak", year: 2026, kind: "Álbum", cover: require("../assets/covers/vidrio.jpg"), tint: "#3f2870" },
  { id: "tierra", title: "Tierra Fría", artistId: "altos", year: 2025, kind: "Álbum", cover: require("../assets/covers/tierra.jpg"), tint: "#2f4a3a" },
  { id: "rojo", title: "Rojo Lento", artistId: "mila", year: 2026, kind: "EP", cover: require("../assets/covers/rojo.jpg"), tint: "#6a1d14" },
];

const t = (id: string, title: string, albumId: string, duration: number, artistIds: string[], explicit = false): Track => ({ id, title, albumId, duration, artistIds, explicit });

export const tracks: Track[] = [
  t("marea-1", "Faro", "marea", 218, ["lia"]),
  t("marea-2", "Sal en las manos", "marea", 201, ["lia"]),
  t("marea-3", "Vuelve la niebla", "marea", 247, ["lia", "sol"]),
  t("neon-1", "Neón Sur", "neon", 176, ["kairo"], true),
  t("neon-2", "Luces de más", "neon", 192, ["kairo", "mila"], true),
  t("neon-3", "Semáforo", "neon", 164, ["kairo"]),
  t("grafito-1", "Línea gris", "grafito", 233, ["onda"]),
  t("grafito-2", "Papel carbón", "grafito", 209, ["onda"]),
  t("grafito-3", "De espaldas", "grafito", 256, ["onda"]),
  t("calle-1", "Calle 9", "calle", 187, ["vento"], true),
  t("calle-2", "Tablero", "calle", 171, ["vento", "kairo"], true),
  t("calle-3", "Hora azul", "calle", 198, ["vento"]),
  t("ambar-1", "Duna", "ambar", 241, ["sol"]),
  t("ambar-2", "Ámbar", "ambar", 226, ["sol"]),
  t("ambar-3", "Kilómetro cero", "ambar", 263, ["sol", "altos"]),
  t("vidrio-1", "Astillas", "vidrio", 284, ["novak"]),
  t("vidrio-2", "Prisma", "vidrio", 312, ["novak"]),
  t("vidrio-3", "Cristal líquido", "vidrio", 297, ["novak", "lia"]),
  t("tierra-1", "Camino de tierra", "tierra", 229, ["altos"]),
  t("tierra-2", "Pinos", "tierra", 215, ["altos"]),
  t("tierra-3", "Tierra fría", "tierra", 274, ["altos"]),
  t("rojo-1", "Rojo lento", "rojo", 203, ["mila"]),
  t("rojo-2", "Telón", "rojo", 189, ["mila"], true),
  t("rojo-3", "Silla vacía", "rojo", 236, ["mila", "onda"]),
];

export const genres: Genre[] = [
  { id: "urbano", name: "Urbano", tint: "#7a1c4d" },
  { id: "trap", name: "Trap", tint: "#2d1b4e" },
  { id: "reggaeton", name: "Reggaetón", tint: "#9b1d42" },
  { id: "hiphop", name: "Hip-hop", tint: "#1c3f80" },
  { id: "rnb", name: "R&B", tint: "#6a1d14" },
  { id: "pop", name: "Pop", tint: "#1b4650" },
  { id: "electronica", name: "Electrónica", tint: "#3f2870" },
  { id: "latina", name: "Música latina", tint: "#8c3b15" },
  { id: "alternativa", name: "Alternativa", tint: "#33424a" },
  { id: "instrumental", name: "Instrumental", tint: "#2e3545" },
  { id: "rock", name: "Rock", tint: "#2f4a3a" },
  { id: "folk", name: "Folk", tint: "#7a3a12" },
  { id: "indie", name: "Indie", tint: "#4b4b50" },
  { id: "mundiales", name: "Éxitos mundiales", tint: "#13426e" },
];

export type RadioStation = {
  id: string;
  title: string;
  subtitle: string;
  category: "emisora" | "genero" | "personalizada" | "artista";
  tint: string;
  badge: string;
  trackIds: string[];
  artistId?: string;
};

export const radioStations: RadioStation[] = [
  { id: "rad-essnt-1", title: "ESSNT 1", subtitle: "En vivo · Selección global de ESSNT", category: "emisora", tint: "#132968", badge: "EN VIVO", trackIds: ["neon-1", "calle-1", "marea-1", "vidrio-2", "rojo-1", "ambar-1", "calle-2", "neon-2"] },
  { id: "rad-noche", title: "ESSNT Noche", subtitle: "Electrónica, R&B y atmósferas lentas", category: "emisora", tint: "#2b164d", badge: "24/7", trackIds: ["vidrio-1", "vidrio-3", "rojo-1", "rojo-3", "marea-3", "grafito-3", "calle-3"] },
  { id: "rad-pulso", title: "Pulso Urbano", subtitle: "Trap, reggaetón y calle sin cortes", category: "genero", tint: "#7a1c4d", badge: "GÉNERO", trackIds: ["neon-1", "neon-2", "neon-3", "calle-1", "calle-2", "rojo-2"] },
  { id: "rad-electro", title: "Cristal FM", subtitle: "Beats de club y sintetizadores", category: "genero", tint: "#3f2870", badge: "GÉNERO", trackIds: ["vidrio-1", "vidrio-2", "vidrio-3", "marea-2", "grafito-2"] },
  { id: "rad-acustica", title: "Carretera & Sol", subtitle: "Folk, indie y guitarras limpias", category: "genero", tint: "#7a3a12", badge: "GÉNERO", trackIds: ["ambar-1", "ambar-2", "ambar-3", "tierra-1", "tierra-2", "tierra-3", "grafito-1"] },
  { id: "rad-para-ti", title: "Tu Radio Personal", subtitle: "Adaptada a tu historial real", category: "personalizada", tint: "#1b4650", badge: "PARA TI", trackIds: ["neon-1", "marea-1", "vidrio-2", "calle-1", "rojo-1", "ambar-2"] },
  { id: "rad-kairo", title: "Radio de KAIRO", subtitle: "KAIRO y sonidos similares", category: "artista", tint: "#6e1941", badge: "ARTISTA", artistId: "kairo", trackIds: ["neon-1", "neon-2", "neon-3", "calle-2", "calle-1", "rojo-2"] },
  { id: "rad-lia", title: "Radio de Lía Morán", subtitle: "Pop atmosférico y voces cercanas", category: "artista", tint: "#19434d", badge: "ARTISTA", artistId: "lia", trackIds: ["marea-1", "marea-2", "marea-3", "ambar-2", "vidrio-3", "rojo-1"] },
  { id: "rad-novak", title: "Radio de NOVA K", subtitle: "Sesión electrónica continua", category: "artista", tint: "#322060", badge: "ARTISTA", artistId: "novak", trackIds: ["vidrio-1", "vidrio-2", "vidrio-3", "marea-1", "grafito-2"] },
];

export const editorial: Playlist[] = [
  { id: "ed-madrugada", title: "Madrugada", description: "Para cuando la ciudad ya se apagó.", owner: "ESSNT MUSIC", editorial: true, trackIds: ["marea-1", "vidrio-2", "rojo-1", "grafito-3", "calle-3", "marea-3", "rojo-3"] },
  { id: "ed-pulso", title: "Pulso urbano", description: "Lo que suena en la calle esta semana.", owner: "ESSNT MUSIC", editorial: true, trackIds: ["neon-1", "calle-1", "calle-2", "neon-2", "rojo-2", "neon-3"] },
  { id: "ed-ruta", title: "Carretera larga", description: "Guitarras, polvo y horizonte.", owner: "ESSNT MUSIC", editorial: true, trackIds: ["ambar-1", "tierra-1", "ambar-3", "tierra-3", "grafito-1", "ambar-2"] },
  { id: "ed-cristal", title: "Cristal", description: "Electrónica para concentrarse.", owner: "ESSNT MUSIC", editorial: true, trackIds: ["vidrio-1", "vidrio-3", "vidrio-2", "marea-2", "grafito-2"] },
];

const words: Record<string, string[]> = {
  "marea-1": ["Hay una luz que gira lejos", "y no me nombra todavía", "Yo cuento olas con los dedos", "tú cuentas noches en la orilla", "Faro, no me dejes sola", "que la niebla ya me sabe el nombre", "Faro, gira una vez más", "y dime dónde queda el norte", "Vuelve el agua, vuelve lenta", "vuelve todo lo que se llevó"],
  "neon-1": ["Bajo la lluvia la calle es un espejo", "rosa en los charcos, humo en el reflejo", "Todo el sur encendido esta noche", "nadie pregunta, nadie reprocha", "Neón, neón, quédate prendido", "que si te apagas me quedo perdido", "Sube el bajo, tiembla la vereda", "lo que pasó en el sur, en el sur se queda", "Neón, neón, hasta que amanezca"],
  "rojo-1": ["Se abre el telón despacio", "como quien no quiere despertar", "Hay una silla en el escenario", "y una canción a medio empezar", "Rojo lento, rojo lento", "así se quema lo que siento", "Baja la luz, quédate cerca", "que esta función no tiene vuelta", "Rojo lento, hasta el final"],
};

const byId = <T extends { id: string }>(list: T[]) => Object.fromEntries(list.map((x) => [x.id, x])) as Record<string, T | undefined>;
const trackMap = byId(tracks);
const albumMap = byId(albums);
const artistMap = byId(artists);

export const getTrack = (id: string | undefined) => (id ? trackMap[id] : undefined);
export const getAlbum = (id: string | undefined) => (id ? albumMap[id] : undefined);
export const getArtist = (id: string | undefined) => (id ? artistMap[id] : undefined);
export const albumOf = (track: Track) => albumMap[track.albumId] as Album;
export const artistNames = (track: Track) => track.artistIds.map((id) => artistMap[id]?.name ?? "").join(", ");
export const albumTracks = (albumId: string) => tracks.filter((x) => x.albumId === albumId);
export const artistTracks = (artistId: string) => tracks.filter((x) => x.artistIds.includes(artistId));
export const artistAlbums = (artistId: string) => albums.filter((x) => x.artistId === artistId);
export const genreTracks = (genreId: string) => tracks.filter((x) => artistMap[x.artistIds[0] ?? ""]?.genre === genreId);
export const getGenre = (id: string | undefined) => genres.find((g) => g.id === id);

/** Synced lines for a track, or undefined when no authorised source has them. */
export function lyricsFor(trackId: string): LyricLine[] | undefined {
  const lines = words[trackId];
  const track = trackMap[trackId];
  if (!lines || !track) return undefined;
  const step = (track.duration - 16) / lines.length;
  return lines.map((text, i) => ({ at: Math.round(8 + i * step), text }));
}

export function formatTime(seconds: number): string {
  const s = Math.max(0, Math.floor(seconds));
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, "0")}`;
}

export function totalLabel(ids: string[]): string {
  const total = ids.reduce((sum, id) => sum + (trackMap[id]?.duration ?? 0), 0);
  const h = Math.floor(total / 3600);
  const m = Math.round((total % 3600) / 60);
  return h > 0 ? `${h} h ${m} min` : `${m} min`;
}

export function search(query: string) {
  const q = query.trim().toLowerCase();
  const has = (s: string) => s.toLowerCase().includes(q);
  return {
    tracks: tracks.filter((x) => has(x.title) || has(artistNames(x))),
    albums: albums.filter((x) => has(x.title)),
    artists: artists.filter((x) => has(x.name)),
    playlists: editorial.filter((x) => has(x.title)),
  };
}

/** Blends two hex colours; `amount` 0 gives `a`, 1 gives `b`. */
export function mix(a: string, b: string, amount: number): string {
  const p = (h: string) => [1, 3, 5].map((i) => parseInt(h.slice(i, i + 2), 16));
  const [x, y] = [p(a), p(b)];
  return `#${x.map((v, i) => Math.round(v + ((y[i] ?? 0) - v) * amount).toString(16).padStart(2, "0")).join("")}`;
}

/** Whole numbers grouped the way they are said in Spanish: 1.429. */
export function miles(n: number): string {
  return String(Math.floor(n)).replace(/\B(?=(\d{3})+(?!\d))/g, ".");
}
