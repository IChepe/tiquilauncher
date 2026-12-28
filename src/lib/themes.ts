// Los 4 temas ticos diseñados en Figma y los temas por país (paises.ts).

import { t } from "./i18n.svelte";
import { PAISES, type PaisId } from "./paises";

export type TicoId = "bosque" | "carreta" | "tricolor" | "arenal";
export type ThemeId = TicoId | PaisId;

export type Theme = {
  id: ThemeId;
  /** Tema de la International Update. */
  pais?: boolean;
  name: string;
  desc: string;
  font: string;
  dark: boolean;
  eyebrow: string;
  greeting: (name: string) => string;
  /** Pares de colores para los íconos de instancias y mods. */
  icons: [string, string][];
  vars: Record<string, string>;
};

/** Valores exactos del archivo de Figma "TiquiLauncher — Propuestas de diseño". */
type FigmaSpec = {
  logo: [string, string, string];
  play: [string, string, string];
  avatar: [string, string];
  navActive: string;
  searchBg: string;
  searchBorder: string;
  chipBg: string;
  chipInk: string;
  topbarBg?: string;
  eyebrowWeight?: string;
  strongWeight?: string;
  cardShadow?: string;
  iconOpacity?: string;
  glassStroke?: string;
  playShadow?: string;
  greetSize?: string;
  greetSpacing?: string;
  chipTop?: string;
  chipBottom?: string;
  medWeight?: string;
};

export function figma(s: FigmaSpec): Record<string, string> {
  return {
    "logo-a": s.logo[0], "logo-b": s.logo[1], "logo-ink": s.logo[2],
    "play-a": s.play[0], "play-b": s.play[1], "play-ink": s.play[2],
    "avatar-a": s.avatar[0], "avatar-b": s.avatar[1],
    "nav-active": s.navActive,
    "topbar-bg": s.topbarBg ?? "transparent",
    "search-bg": s.searchBg, "search-border": s.searchBorder,
    "eyebrow-weight": s.eyebrowWeight ?? "600",
    "strong-weight": s.strongWeight ?? "600",
    "chip-bg": s.chipBg, "chip-ink": s.chipInk,
    "chip-top": s.chipTop ?? "auto", "chip-bottom": s.chipBottom ?? "20px",
    "card-shadow": s.cardShadow ?? "none",
    "icon-opacity": s.iconOpacity ?? "0.92",
    "glass-stroke": s.glassStroke ?? "rgba(255,255,255,.16)",
    "play-shadow": s.playShadow ?? "none",
    "greet-size": s.greetSize ?? "42px",
    "greet-spacing": s.greetSpacing ?? "-0.02em",
    "w-med": s.medWeight ?? "500",
  };
}

const TICOS: Record<TicoId, Theme> = {
  bosque: {
    id: "bosque",
    name: "Bosque Nuboso",
    desc: "Verde selva de Monteverde. Oscuro y limpio.",
    font: '"Outfit"',
    dark: true,
    eyebrow: "MONTEVERDE · BOSQUE NUBOSO",
    greeting: (n) => t("¡Pura vida, {name}!", { name: n }),
    icons: [["#3ddc84", "#15803d"], ["#22d3ee", "#0e7490"], ["#a3e635", "#4d7c0f"], ["#fbbf24", "#b45309"]],
    vars: {
      bg: "#0d1411", rail: "#0a100d", surface: "#131c17", "surface-2": "#1b2720", "surface-3": "#24342b",
      border: "#22332a", "border-strong": "#2f4539", text: "#e8f2ec", muted: "#8aa496", faint: "#5d7468",
      accent: "#3ddc84", "accent-2": "#a3e635", "on-accent": "#052012", "accent-soft": "rgba(61,220,132,.12)",
      "hero-text": "#ffffff", "hero-muted": "#c9e3d4", "hero-eyebrow": "#3ddc84", danger: "#ff5d6c",
      ...figma({
        logo: ["#3ddc84", "#a3e635", "#052012"], play: ["#3ddc84", "#a3e635", "#052012"], avatar: ["#22d3ee", "#0e7490"],
        navActive: "#1b2720", searchBg: "#131c17", searchBorder: "#22332a", chipBg: "rgba(0,0,0,.35)", chipInk: "#c9e3d4",
      }),
    },
  },
  carreta: {
    id: "carreta",
    name: "Carreta de Sarchí",
    desc: "Las ruedas pintadas de la carreta típica. Cálido y artesanal.",
    font: '"Bricolage Grotesque"',
    dark: true,
    eyebrow: "SARCHÍ · ARTESANÍA TICA",
    greeting: (n) => t("¡Qué buena nota, {name}!", { name: n }),
    icons: [["#f6c945", "#d97706"], ["#ef4444", "#991b1b"], ["#3b82f6", "#1e3a8a"], ["#f08a24", "#c2410c"]],
    vars: {
      bg: "#170e0b", rail: "#120a08", surface: "#21140f", "surface-2": "#2e1c15", "surface-3": "#3b261d",
      border: "#3a251c", "border-strong": "#4d3226", text: "#fbeee3", muted: "#b89b88", faint: "#7f6656",
      accent: "#f6c945", "accent-2": "#f08a24", "on-accent": "#2a1400", "accent-soft": "rgba(246,201,69,.12)",
      "hero-text": "#fff7ec", "hero-muted": "#e8cdb5", "hero-eyebrow": "#f6c945", danger: "#ff6b5d",
      ...figma({
        logo: ["#f6c945", "#f08a24", "#2a1400"], play: ["#f6c945", "#f08a24", "#2a1400"], avatar: ["#3b82f6", "#1e3a8a"],
        navActive: "#2e1c15", searchBg: "#21140f", searchBorder: "#3a251c", chipBg: "rgba(0,0,0,.45)", chipInk: "#e8cdb5",
      }),
    },
  },
  tricolor: {
    id: "tricolor",
    name: "Tricolor",
    desc: "Modo claro con los colores de la bandera. Fresco y oficial.",
    font: '"Plus Jakarta Sans"',
    dark: false,
    eyebrow: "COSTA RICA · PURA VIDA",
    greeting: (n) => t("¡Pura vida, {name}!", { name: n }),
    icons: [["#d5203a", "#8f1023"], ["#1f4fa3", "#0b1f4b"], ["#3b82f6", "#1d4ed8"], ["#ef4058", "#be123c"]],
    vars: {
      bg: "#f4f6fb", rail: "#ffffff", surface: "#ffffff", "surface-2": "#eef1f8", "surface-3": "#e3e8f2",
      border: "#e1e6f0", "border-strong": "#cdd5e3", text: "#0b1f4b", muted: "#5d6b86", faint: "#8b96ab",
      accent: "#d5203a", "accent-2": "#ef4058", "on-accent": "#ffffff", "accent-soft": "#fde8eb",
      "hero-text": "#ffffff", "hero-muted": "#c9d4ef", "hero-eyebrow": "#ff8a9a", danger: "#d5203a",
      ...figma({
        logo: ["#d5203a", "#8f1023", "#ffffff"], play: ["#ef4058", "#d5203a", "#ffffff"], avatar: ["#1f4fa3", "#0b1f4b"],
        navActive: "#fde8eb", topbarBg: "#ffffff", searchBg: "#eef1f8", searchBorder: "transparent",
        eyebrowWeight: "700", strongWeight: "700", chipBg: "rgba(11,31,75,.75)", chipInk: "#ffffff",
        cardShadow: "0 4px 14px rgba(10,31,77,.06)", iconOpacity: "0.95", glassStroke: "rgba(255,255,255,.2)",
      }),
    },
  },
  arenal: {
    id: "arenal",
    name: "Arenal al atardecer",
    desc: "El volcán Arenal al caer el sol. Dramático y premium.",
    font: '"Sora"',
    dark: true,
    eyebrow: "LA FORTUNA · VOLCÁN ARENAL",
    greeting: (n) => t("¡Upe! Bienvenido, {name}", { name: n }),
    icons: [["#ff7a3d", "#c2410c"], ["#c084fc", "#7e22ce"], ["#ffb45e", "#d97706"], ["#f472b6", "#be185d"]],
    vars: {
      bg: "#120b17", rail: "#0e0812", surface: "#1b1222", "surface-2": "#28192f", "surface-3": "#33223d",
      border: "#33223d", "border-strong": "#45304f", text: "#f6eef8", muted: "#a993b3", faint: "#6f5b79",
      accent: "#ff7a3d", "accent-2": "#ffb45e", "on-accent": "#2a0e00", "accent-soft": "rgba(255,122,61,.13)",
      "hero-text": "#ffffff", "hero-muted": "#f3d2c2", "hero-eyebrow": "#ffb45e", danger: "#ff5d7a",
      ...figma({
        logo: ["#ff7a3d", "#ffb45e", "#2a0e00"], play: ["#ff7a3d", "#ffb45e", "#2a0e00"], avatar: ["#c084fc", "#7e22ce"],
        navActive: "#28192f", searchBg: "#1b1222", searchBorder: "#33223d", chipBg: "rgba(0,0,0,.4)", chipInk: "#f3d2c2",
        playShadow: "0 8px 24px -4px rgba(255,122,61,.45)", greetSize: "40px", greetSpacing: "-0.03em",
        chipTop: "24px", chipBottom: "auto", medWeight: "400",
      }),
    },
  },
};

export const TICO_LIST = Object.values(TICOS);
export const PAIS_LIST = Object.values(PAISES);
export const THEMES: Record<ThemeId, Theme> = { ...TICOS, ...PAISES };

export function applyTheme(id: ThemeId) {
  const t = THEMES[id] ?? THEMES.bosque;
  const root = document.documentElement;
  for (const [k, v] of Object.entries(t.vars)) root.style.setProperty(`--${k}`, v);
  root.style.setProperty("--font", `${t.font}, "Segoe UI", system-ui, sans-serif`);
  root.style.colorScheme = t.dark ? "dark" : "light";
  root.dataset.theme = t.id;
}

export function iconGradient(themeId: ThemeId, index: number) {
  const pair = THEMES[themeId].icons[((index % 4) + 4) % 4];
  return `linear-gradient(135deg, ${pair[0]}, ${pair[1]})`;
}
