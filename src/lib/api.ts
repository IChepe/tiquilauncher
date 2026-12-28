import { invoke } from "@tauri-apps/api/core";
import type { ThemeId } from "./themes";
import type { Lang, LangSetting } from "./i18n.svelte";

export type Loader = "vanilla" | "fabric" | "quilt" | "forge" | "neoforge";

export type Instance = {
  id: string;
  name: string;
  version: string;
  loader: Loader;
  loaderVersion?: string | null;
  iconUrl?: string | null;
  /** Ícono elegido (bloque, objeto, mob o imagen propia) como PNG. */
  iconData?: string | null;
  created: number;
  lastPlayed?: number | null;
  accent: number;
  /** Cliente integrado: "tiquiclient" = Fabric con el mod TiquiClient y FPS Boost. */
  client?: string | null;
  /** Solo para esta instancia; null = los ajustes generales. */
  ramMb?: number | null;
  javaPath?: string | null;
  javaArgs?: string | null;
};

export type Settings = {
  ramMb: number;
  javaPath: string | null;
  /** Argumentos extra de Java. */
  javaArgs: string;
  showSnapshots: boolean;
  theme: ThemeId;
  animations: boolean;
  /** Instalar el mod TiquiCapes para ver las capas de TiquiLauncher en el juego. */
  capes: boolean;
  /** Estilo del botón Jugar. */
  playStyle: PlayStyle;
  /** "es" | "en", o "" para usar el idioma del sistema. */
  language: LangSetting;
};

export type PlayStyle = "tiqui" | "minecraft";

export type VersionEntry = {
  id: string;
  type: "release" | "snapshot" | "old_beta" | "old_alpha";
  url: string;
  releaseTime: string;
};

export type Account = { uuid: string; name: string };
export type DeviceCode = { userCode: string; verificationUri: string; expiresIn: number };
export type AuthStatus = { state: "waiting" | "xbox" | "minecraft" | "done" | "error"; message: string | null; account: Account | null };

export type SkinProfile = {
  name: string;
  uuid: string;
  skin: { variant: "classic" | "slim"; dataUrl: string } | null;
  capes: { id: string; alias: string; active: boolean; dataUrl: string }[];
};
export type TiquiCape = {
  id: string;
  name: string;
  nameEn?: string;
  collection: string;
  series: string;
  /** La textura mide 64·scale × 32·scale. */
  scale: number;
  /** 1 = capa fija. */
  frames: number;
  frameMs: number;
  /** Textura completa (primer fotograma). */
  dataUrl: string;
};
/** Sombrero de TiquiLauncher (lo dibuja TiquiClient). */
export type TiquiHat = {
  id: string;
  name: string;
  nameEn: string;
  collection: string;
  /** Actualización en la que salió ("navidad"). */
  update: string;
  rev: string;
  /** Miniatura. */
  dataUrl: string;
};
/** Caras del sombrero que brillan o se mueven juntas (ver cloudflare/capes/scripts/sombreros/motor.mjs). */
/** Mascota, color o accesorio del catálogo. */
export type PetItem = { id: string; name: string; nameEn: string; collection: string; rev: string; muestra: string; dataUrl: string };
export type PetCatalog = { pets: PetItem[]; colors: PetItem[]; accessories: PetItem[] };
/** [propiedad, onda, amplitud, ms, fase, estado] (ver cloudflare/capes/scripts/mascotas/motor.mjs) */
export type PetChannel = [string, string, number, number, number?, number?];
export type PetModelData = {
  model: {
    id: string; w: number; h: number; colores?: number; s?: number; x?: number; alto?: number; lugar?: string;
    huesos: { n: string; padre: number; p: [number, number, number]; r?: [number, number, number]; ch?: PetChannel[] }[];
    anclas?: Record<string, { b: number; p: [number, number, number]; s: number }>;
    parts: { b: number; glow?: boolean; q: number[] }[];
  };
  texture: string;
};

export type HatPart = {
  glow: boolean;
  anim?: { t: "spin" | "swing" | "bob"; axis: "x" | "y" | "z"; p: [number, number, number]; ms: number; amp: number; phase: number };
  /** Por vértice: x, y, z (centésimas de pixel) y u, v (pixels de la textura). Cada 4 vértices, una cara. */
  q: number[];
};
export type HatModelData = {
  model: { id: string; w: number; h: number; frames: number; frameMs: number; parts: HatPart[] };
  texture: string;
};
/** Alas de TiquiLauncher (van aparte de la capa). */
export type TiquiWing = {
  id: string;
  name: string;
  nameEn?: string;
  collection: string;
  series: string;
  /** Capa que hace conjunto con estas alas. */
  set: string;
  /** Tamaño de un fotograma de UNA capa de profundidad: un ala (la derecha vista desde atrás). */
  w: number;
  h: number;
  /** Capas de profundidad, una al lado de la otra en la textura (la 0 pegada a la espalda). */
  layers: number;
  rootX: number;
  rootY: number;
  /** Columna donde se dobla el ala. */
  joint: number;
  frames: number;
  frameMs: number;
  flap: "bird" | "bat" | "flutter" | "hover";
  /** Un bit por capa que brilla en la oscuridad. */
  glowMask: number;
  /** 1 simple · 2 medio · 3 detallado */
  detail: number;
  size: number;
  /** Fotogramas uno debajo de otro; en cada fila, las capas una al lado de la otra. */
  dataUrl: string;
};
/** Streamer con cosméticos exclusivos, que se reclaman mientras transmite. */
export type Partner = {
  id: string;
  name: string;
  /** Canal de Twitch. */
  twitch: string;
  /** "#rrggbb", o vacío. */
  color: string;
  /** Se puede reclamar ahora. */
  live: boolean;
  /** Todavía no se estrena: solo hay siluetas. */
  soon?: boolean;
  /** Regalos del staff: solo se le enseñan a quien los tiene. */
  staff?: boolean;
  silhouettes?: { kind: "pet" | "hat" | "wings" | "cape"; dataUrl: string }[];
  capes: TiquiCape[];
  wings: TiquiWing[];
  hats: TiquiHat[];
  pets: PetItem[];
};
/** Piezas de un país (International Update). */
export type World = { id: string; capes: TiquiCape[]; wings: TiquiWing[]; hats: TiquiHat[]; pets: PetItem[] };
export type LibrarySkin = { id: string; name: string; variant: "classic" | "slim"; added: number; dataUrl: string };

export type ContentKind = "mod" | "modpack" | "resourcepack" | "shader" | "datapack";
export type Source = "modrinth" | "curseforge";
export type ManualFile = { name: string; url: string };
export type ModpackResult = { instance: Instance; manual: ManualFile[] };
export type PackVersion = {
  id: string;
  name: string;
  number: string;
  gameVersions: string[];
  loaders: string[];
  date: string;
};
export type ProjectHit = {
  project_id: string;
  slug: string;
  title: string;
  description: string;
  author: string;
  icon_url: string | null;
  downloads: number;
  follows: number;
  categories: string[];
  project_type: string;
};
export type SearchResult = { hits: ProjectHit[]; offset: number; limit: number; total_hits: number };
export type ContentItem = { file: string; enabled: boolean; title: string; iconUrl: string | null; projectId: string | null };

export type Progress = { instance: string; stage: string; current: number; total: number };
export type GameLog = { instance: string; line: string };
export type GameState = { instance: string; running: boolean; code: number | null };

export const api = {
  appInfo: () => invoke<{ version: string; curseforge: boolean }>("app_info"),
  /** Versiones de Minecraft que existen para ese cargador. */
  loaderVersions: (loader: string) => invoke<string[]>("loader_versions", { loader }),
  versions: (snapshots: boolean) => invoke<VersionEntry[]>("get_versions", { snapshots }),
  listInstances: () => invoke<Instance[]>("list_instances"),
  createInstance: (name: string, version: string, loader: Loader, client: string | null = null) =>
    invoke<Instance>("create_instance", { name, version, loader, client }),
  deleteInstance: (id: string) => invoke<void>("delete_instance", { id }),
  openFolder: (id: string) => invoke<void>("open_instance_folder", { id }),
  gameTextures: (paths: string[]) => invoke<Record<string, string>>("game_textures", { paths }),
  readImageFile: (path: string) => invoke<string>("read_image_file", { path }),
  /** null = usar los ajustes generales. */
  setInstanceJava: (id: string, ramMb: number | null, javaPath: string | null, javaArgs: string | null) => invoke<Instance>("set_instance_java", { id, ramMb, javaPath, javaArgs }),
  setInstanceIcon: (id: string, data: string | null) => invoke<Instance>("set_instance_icon", { id, data }),
  getSettings: () => invoke<Settings>("get_settings"),
  saveSettings: (settings: Settings) => invoke<void>("save_settings", { settings }),
  setLanguage: (lang: Lang) => invoke<void>("set_language", { lang }),
  running: () => invoke<string[]>("running_instances"),
  launch: (id: string) => invoke<void>("launch_instance", { id }),
  stop: (id: string) => invoke<boolean>("stop_instance", { id }),

  getAccount: () => invoke<Account | null>("get_account"),
  loginStart: () => invoke<DeviceCode>("login_start"),
  loginCancel: () => invoke<void>("login_cancel"),
  logout: () => invoke<void>("logout"),

  skinProfile: () => invoke<SkinProfile>("skin_profile"),
  skinReadFile: (path: string) => invoke<string>("skin_read_file", { path }),
  skinUpload: (path: string, variant: string, saveAs: string | null) =>
    invoke<SkinProfile>("skin_upload", { path, variant, saveAs }),
  skinUseLibrary: (id: string) => invoke<SkinProfile>("skin_use_library", { id }),
  capesCatalog: () => invoke<TiquiCape[]>("capes_catalog"),
  /** Caras de afuera de cada fotograma (10·scale × 16·scale cada una), de arriba a abajo. */
  capesFrames: (id: string) => invoke<string>("capes_frames", { id }),
  capesCurrent: () => invoke<string | null>("capes_current"),
  capesSet: (cape: string | null) => invoke<string | null>("capes_set", { cape }),
  wingsCatalog: () => invoke<TiquiWing[]>("wings_catalog"),
  wingsCurrent: () => invoke<string | null>("wings_current"),
  wingsSet: (wings: string | null) => invoke<string | null>("wings_set", { wings }),
  petsCatalog: () => invoke<PetCatalog>("pets_catalog"),
  petsModel: (id: string, accessory = false) => invoke<PetModelData>("pets_model", { id, accessory }),
  petsCurrent: () => invoke<string | null>("pets_current"),
  petsSet: (pet: string | null) => invoke<string | null>("pets_set", { pet }),
  world: (country: string) => invoke<World>("world", { country }),
  hatsCatalog: () => invoke<TiquiHat[]>("hats_catalog"),
  hatsModel: (id: string) => invoke<HatModelData>("hats_model", { id }),
  hatsCurrent: () => invoke<string | null>("hats_current"),
  hatsSet: (hat: string | null) => invoke<string | null>("hats_set", { hat }),
  partnersList: () => invoke<Partner[]>("partners_list"),
  /** Exclusivos ya reclamados: "hat:id", "pet:id", "wings:id" o "cape:id". */
  partnersClaims: () => invoke<string[]>("partners_claims"),
  partnersClaim: (partner: string) => invoke<string[]>("partners_claim", { partner }),
  capesVersions: () => invoke<string[]>("capes_versions"),
  tiquiclientVersions: () => invoke<string[]>("tiquiclient_versions"),
  namemcOpen: () => invoke<void>("namemc_open"),
  namemcPreview: (link: string) =>
    invoke<{ reference: string; dataUrl: string; variant: "classic" | "slim" | null; label: string }>("namemc_preview", { link }),
  namemcApply: (reference: string, variant: string, saveAs: string | null) =>
    invoke<SkinProfile>("namemc_apply", { reference, variant, saveAs }),
  skinReset: () => invoke<SkinProfile>("skin_reset"),
  capeSet: (id: string | null) => invoke<SkinProfile>("cape_set", { id }),
  skinLibrary: () => invoke<LibrarySkin[]>("skin_library"),
  skinLibraryDelete: (id: string) => invoke<void>("skin_library_delete", { id }),

  search: (
    source: Source,
    query: string,
    kind: ContentKind,
    gameVersion: string | null,
    loader: string | null,
    index: string,
    offset: number,
  ) => invoke<SearchResult>("mr_search", { source, query, kind, gameVersion, loader, index, offset }),
  install: (instance: string, project: string, kind: ContentKind, world: string | null) =>
    invoke<string[]>("mr_install", { instance, project, kind, world }),
  modpackVersions: (project: string) => invoke<PackVersion[]>("mr_modpack_versions", { project }),
  installModpack: (project: string, version: string | null = null) =>
    invoke<ModpackResult>("mr_install_modpack", { project, version }),
  importModpack: (path: string) => invoke<ModpackResult>("import_modpack", { path }),
  exportModpack: (instance: string, format: "modrinth" | "curseforge", path: string) =>
    invoke<void>("export_modpack", { instance, format, path }),
  listContent: (instance: string, kind: ContentKind) => invoke<ContentItem[]>("list_content", { instance, kind }),
  toggleContent: (instance: string, kind: ContentKind, file: string, enabled: boolean) =>
    invoke<void>("toggle_content", { instance, kind, file, enabled }),
  deleteContent: (instance: string, kind: ContentKind, file: string) =>
    invoke<void>("delete_content", { instance, kind, file }),
  listWorlds: (instance: string) => invoke<string[]>("list_worlds", { instance }),
};

export function formatCount(n: number) {
  if (n >= 1e6) return `${(n / 1e6).toFixed(1)} M`;
  if (n >= 1e3) return `${(n / 1e3).toFixed(1)} k`;
  return String(n);
}

/** Nombre del tipo de instancia para mostrar: "TiquiClient" o el cargador. */
export function instanceKind(inst: { loader: string; client?: string | null }) {
  return inst.client === "tiquiclient" ? "TiquiClient" : loaderName(inst.loader);
}

export function loaderName(l: string) {
  const names: Record<string, string> = { fabric: "Fabric", quilt: "Quilt", forge: "Forge", neoforge: "NeoForge" };
  return names[l] ?? "Vanilla";
}
