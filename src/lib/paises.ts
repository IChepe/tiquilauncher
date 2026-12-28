// International Update: un tema por cada país de Latinoamérica, con su banner, su animal y su paleta.
import { t } from "./i18n.svelte";
import { figma, type Theme } from "./themes";

/** [id, país, lugar, animal, saludo, fondo, acento, acento 2, tercero, cuarto] */
const LISTA = [
  ["argentina", "Argentina", "Glaciar Perito Moreno", "Puma", "¡Che, bienvenido, {name}!", "#0b1420", "#74acdf", "#f6b40e", "#a9d4ff", "#e58a3c"],
  ["bolivia", "Bolivia", "Salar de Uyuni", "Flamenco andino", "¡Qué tal, {name}!", "#180f1c", "#ff7f9e", "#f9c846", "#a78bfa", "#2fae72"],
  ["brasil", "Brasil", "Pan de Azúcar", "Guacamayo azul", "¡Oi, {name}!", "#07150f", "#ffd21f", "#22c55e", "#3b82f6", "#ff9a3c"],
  ["chile", "Chile", "Torres del Paine", "Huemul", "¡Hola, {name}!", "#0c1222", "#7cc4ff", "#ff5a5f", "#b8a6ff", "#d9a066"],
  ["colombia", "Colombia", "Valle de Cocora", "Cóndor andino", "¡Quiubo, {name}!", "#11160a", "#fcd116", "#8bd450", "#4b7bec", "#ff5a4d"],
  ["costarica", "Costa Rica", "Volcán Arenal", "Perezoso", "¡Pura vida, {name}!", "#0c1610", "#4ade80", "#ff6b5e", "#4b8bff", "#e0a45c"],
  ["cuba", "Cuba", "Valle de Viñales", "Tocororo", "¡Qué bolá, {name}!", "#0b1520", "#ff5c6c", "#5aa9ff", "#e9c46a", "#43b581"],
  ["ecuador", "Ecuador", "Islas Galápagos", "Tortuga gigante", "¡Hola, {name}!", "#081719", "#38d6c4", "#ffdd3c", "#5fa8ff", "#ff8f7a"],
  ["elsalvador", "El Salvador", "Volcán de Izalco", "Torogoz", "¡Qué onda, {name}!", "#0c1420", "#34c3c9", "#ff9a4a", "#6c9bff", "#ff6f61"],
  ["guatemala", "Guatemala", "Tikal", "Quetzal", "¡Qué onda, {name}!", "#06161a", "#2fd6a0", "#6cc3f5", "#ff5757", "#f3cf5b"],
  ["haiti", "Haití", "Ciudadela Laferrière", "Trogón", "¡Bienvenido, {name}!", "#190c14", "#ff6a5c", "#58c26a", "#ffb35c", "#6f8cff"],
  ["honduras", "Honduras", "Ruinas de Copán", "Guara roja", "¡Qué onda, {name}!", "#0a1712", "#3fd0e8", "#ff4f4f", "#ffd23c", "#69c95b"],
  ["mexico", "México", "Chichén Itzá", "Jaguar", "¡Qué onda, {name}!", "#170d12", "#ff9a3c", "#2fc27b", "#ff4f8b", "#ffd166"],
  ["nicaragua", "Nicaragua", "Isla de Ometepe", "Tortuga paslama", "¡Hola, {name}!", "#150e1e", "#ff8fb0", "#6fa8ff", "#c08bff", "#7fd1a5"],
  ["panama", "Panamá", "Canal de Panamá", "Águila arpía", "¡Qué xopá, {name}!", "#0c1024", "#ff5b66", "#6d8bff", "#6fcf5f", "#ffc94a"],
  ["paraguay", "Paraguay", "Misiones Jesuíticas", "Pájaro campana", "¡Mba'éichapa, {name}!", "#180d0a", "#ff7a4d", "#6aa2ff", "#ffc56b", "#4fc08d"],
  ["peru", "Perú", "Machu Picchu", "Llama", "¡Habla, {name}!", "#130e1e", "#ff5d73", "#ffd27a", "#a88bff", "#5fd0a0"],
  ["puertorico", "Puerto Rico", "Castillo San Felipe del Morro", "Coquí", "¡Wepa, {name}!", "#0a0f22", "#ffb547", "#5f8dff", "#ff6262", "#c98a5c"],
  ["dominicana", "República Dominicana", "Playa del Caribe", "Iguana rinoceronte", "¡Qué lo qué, {name}!", "#06161e", "#2ec8ea", "#ff5f6b", "#f2d28b", "#5b8bff"],
  ["uruguay", "Uruguay", "Faro de José Ignacio", "Carpincho", "¡Bo, {name}!", "#0c1420", "#6db3ff", "#fcd34d", "#8ccf6f", "#d98b52"],
  ["venezuela", "Venezuela", "Salto Ángel", "Turpial", "¡Épale, {name}!", "#150f16", "#ffb51f", "#ff6a6a", "#5fb0ff", "#c78bff"],
] as const;

/** Código de dos letras de cada país en el servidor de cosméticos. */
export const PAIS_CODES: Record<PaisId, string> = {
  argentina: "ar", bolivia: "bo", brasil: "br", chile: "cl", colombia: "co", costarica: "cr", cuba: "cu", ecuador: "ec", elsalvador: "sv", guatemala: "gt", haiti: "ht",
  honduras: "hn", mexico: "mx", nicaragua: "ni", panama: "pa", paraguay: "py", peru: "pe", puertorico: "pr", dominicana: "do", uruguay: "uy", venezuela: "ve",
};

export type PaisId = (typeof LISTA)[number][0];

const rgb = (c: string) => [1, 3, 5].map((i) => parseInt(c.slice(i, i + 2), 16));
const mix = (a: string, b: string, k: number) => {
  const x = rgb(a), y = rgb(b);
  return "#" + x.map((v, i) => Math.round(v + (y[i] - v) * k).toString(16).padStart(2, "0")).join("");
};
const alfa = (c: string, a: number) => `rgba(${rgb(c).join(",")},${a})`;

function tema([id, pais, lugar, animal, saludo, bg, a, b, c, d]: (typeof LISTA)[number]): Theme {
  const claro = mix(a, "#ffffff", 0.88), tinta = mix(bg, "#000000", 0.35), oscuro = (x: string) => mix(x, "#000000", 0.45);
  const capa = (k: number) => mix(bg, mix(a, "#ffffff", 0.35), k);
  return {
    id, pais: true, name: pais, desc: `${lugar} · ${animal}`, font: '"Outfit"', dark: true,
    eyebrow: `${pais.toUpperCase()} · ${lugar.toUpperCase()}`,
    greeting: (n) => t(saludo, { name: n }),
    icons: [[a, oscuro(a)], [b, oscuro(b)], [c, oscuro(c)], [d, oscuro(d)]],
    vars: {
      bg, rail: mix(bg, "#000000", 0.25), surface: capa(0.045), "surface-2": capa(0.095), "surface-3": capa(0.15),
      border: capa(0.14), "border-strong": capa(0.22), text: claro, muted: mix(claro, bg, 0.38), faint: mix(claro, bg, 0.6),
      accent: a, "accent-2": b, "on-accent": tinta, "accent-soft": alfa(a, 0.13),
      "hero-text": "#ffffff", "hero-muted": mix(a, "#ffffff", 0.78), "hero-eyebrow": mix(a, "#ffffff", 0.2), danger: "#ff5d6c",
      ...figma({
        logo: [a, b, tinta], play: [a, mix(a, b, 0.45), tinta], avatar: [c, oscuro(c)],
        navActive: capa(0.095), searchBg: capa(0.045), searchBorder: capa(0.14), chipBg: "rgba(0,0,0,.45)", chipInk: claro,
        playShadow: `0 8px 24px -6px ${alfa(a, 0.45)}`,
      }),
    },
  };
}

export const PAISES = Object.fromEntries(LISTA.map((l) => [l[0], tema(l)])) as Record<PaisId, Theme>;
