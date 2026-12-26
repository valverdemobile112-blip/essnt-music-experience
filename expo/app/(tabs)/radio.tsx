import { LinearGradient } from "expo-linear-gradient";
import { router } from "expo-router";
import { Pressable, useWindowDimensions, View } from "react-native";

import { Cover } from "@/components/essnt/Cover";
import { Icon } from "@/components/essnt/Icon";
import { onArt } from "@/components/essnt/ink";
import { Row, SectionTitle, TabScroll } from "@/components/essnt/parts";
import { T } from "@/components/essnt/T";
import { avatar, getAlbum, getArtist, getTrack, radioStations, type RadioStation } from "@/lib/catalog";
import { impact } from "@/lib/haptics";
import { playTracks, recordRadio, useStore } from "@/lib/store";
import { useThemeColors } from "@/lib/theme";
import { ago } from "@/lib/when";

function StationCard({ station, width }: { station: RadioStation; width: number }) {
  const firstTrack = getTrack(station.trackIds[0]);
  const cover = firstTrack ? getAlbum(firstTrack.albumId)?.cover : undefined;
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={`Escuchar ${station.title}`}
      onPress={() => {
        impact();
        recordRadio(station.id);
        playTracks(station.trackIds, 0, station.title);
      }}
      style={{ width, height: width * 0.72, borderRadius: 24, overflow: "hidden" }}
      className="active:opacity-85"
    >
      <LinearGradient
        colors={[station.tint, "#09090d"]}
        start={{ x: 0, y: 0 }}
        end={{ x: 1, y: 1 }}
        style={{ flex: 1, padding: 18, justifyContent: "space-between" }}
      >
        <View className="flex-row items-center justify-between">
          <View className="rounded-full px-[10px] py-[4px]" style={{ backgroundColor: "rgba(255,255,255,0.18)" }}>
            <T w="b" className="text-[11px]" style={{ color: "#ffffff", letterSpacing: 1 }}>
              {station.badge}
            </T>
          </View>
          {cover ? <Cover source={cover} size={46} radius={12} /> : <Icon name="dot.radiowaves.left.and.right" size={24} color="#ffffff" />}
        </View>
        <View className="gap-[4px]">
          <T w="b" className="text-[22px] leading-[27px]" style={{ color: "#ffffff" }}>
            {station.title}
          </T>
          <T numberOfLines={2} className="text-[13px] leading-[18px]" style={{ color: onArt.dim }}>
            {station.subtitle}
          </T>
        </View>
      </LinearGradient>
    </Pressable>
  );
}

export default function RadioScreen() {
  const { width } = useWindowDimensions();
  const c = useThemeColors();
  const radioHistory = useStore((s) => s.radioHistory);
  const heroW = Math.min(width - 40, 340);
  const featured = radioStations.filter((s) => s.category === "emisora");
  const byGenre = radioStations.filter((s) => s.category === "genero");
  const personal = radioStations.filter((s) => s.category === "personalizada");
  const byArtist = radioStations.filter((s) => s.category === "artista");

  return (
    <TabScroll>
      <View className="flex-row items-center justify-between px-margin pb-stack pt-inset">
        <T w="b" className="text-[36px] leading-[42px]">Radio</T>
        <Pressable accessibilityRole="button" accessibilityLabel="Tu perfil" onPress={() => router.navigate("/profile")} className="active:opacity-75">
          <Cover source={avatar} size={40} radius={20} />
        </Pressable>
      </View>

      <SectionTitle title="Emisoras ESSNT" />
      <Row>
        {featured.map((st) => (
          <StationCard key={st.id} station={st} width={heroW} />
        ))}
      </Row>

      <SectionTitle title="Radio personalizada" />
      <View className="px-margin">
        {personal.map((st) => (
          <StationCard key={st.id} station={st} width={Math.min(width - 40, 600)} />
        ))}
      </View>

      <SectionTitle title="Por género" />
      <Row>
        {byGenre.map((st) => (
          <StationCard key={st.id} station={st} width={220} />
        ))}
      </Row>

      <SectionTitle title="Basadas en artistas" />
      <Row>
        {byArtist.map((st) => {
          const artist = getArtist(st.artistId);
          const cover = artist ? getAlbum(artist.albumId)?.cover : undefined;
          return (
            <Pressable
              key={st.id}
              accessibilityRole="button"
              onPress={() => {
                impact();
                recordRadio(st.id);
                playTracks(st.trackIds, 0, st.title);
              }}
              style={{ width: 152 }}
              className="items-center gap-stack rounded-card border border-border bg-card p-inset active:opacity-80"
            >
              {cover ? <Cover source={cover} size={84} radius={42} /> : null}
              <T w="s" numberOfLines={1} className="text-center text-[15px] leading-[20px]">
                {st.title}
              </T>
              <T numberOfLines={1} className="text-center text-[12px] text-muted-foreground">
                Reproducción continua
              </T>
            </Pressable>
          );
        })}
      </Row>

      {radioHistory.length > 0 ? (
        <>
          <SectionTitle title="Historial de emisoras" />
          <View className="mx-margin overflow-hidden rounded-card bg-card">
            {radioHistory.slice(0, 5).map((entry, i) => {
              const st = radioStations.find((s) => s.id === entry.stationId);
              if (!st) return null;
              return (
                <Pressable
                  key={`${st.id}-${entry.at}`}
                  accessibilityRole="button"
                  onPress={() => {
                    impact();
                    recordRadio(st.id);
                    playTracks(st.trackIds, 0, st.title);
                  }}
                  className={`min-h-[60px] flex-row items-center gap-item px-inset active:bg-secondary ${i === Math.min(radioHistory.length, 5) - 1 ? "" : "border-b-hairline border-border"}`}
                >
                  <View className="h-[40px] w-[40px] items-center justify-center rounded-control" style={{ backgroundColor: st.tint }}>
                    <Icon name="dot.radiowaves.left.and.right" size={18} color="#ffffff" />
                  </View>
                  <View className="flex-1">
                    <T w="m" className="text-[16px] leading-[21px]">{st.title}</T>
                    <T className="text-[13px] text-muted-foreground">{ago(entry.at)}</T>
                  </View>
                  <Icon name="play.fill" size={16} color={c.mutedForeground} />
                </Pressable>
              );
            })}
          </View>
        </>
      ) : null}

      <T className="px-margin pt-group text-[12px] leading-[17px] text-muted-foreground">
        Nota: Estas emisoras generan colas continuas a partir del catálogo local. Las transmisiones en directo externas se habilitarán al conectar una fuente autorizada en la API.
      </T>
    </TabScroll>
  );
}
