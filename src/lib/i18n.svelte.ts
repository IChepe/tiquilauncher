// Idiomas del launcher: español (el texto original, que también sirve de clave) e inglés.
//
// Uso: t("Jugar") → "Play" en inglés. Con valores: t("Hola, {name}", { name }).
// Las traducciones viven en ./locales/en.ts. Si falta una, se muestra el español.
import en from "./locales/en";

export type Lang = "es" | "en";
/** "" = automático (según el idioma del sistema). */
export type LangSetting = "" | Lang;

export const LANGUAGES: { id: Lang; name: string }[] = [
  { id: "es", name: "Español" },
  { id: "en", name: "English" },
];

export function systemLang(): Lang {
  const langs = typeof navigator === "undefined" ? [] : (navigator.languages ?? [navigator.language]);
  return langs.some((l) => l?.toLowerCase().startsWith("es")) ? "es" : "en";
}

class I18n {
  lang = $state<Lang>(systemLang());
}
export const i18n = new I18n();

const DICTS: Record<Lang, Record<string, string> | null> = { es: null, en };

function fill(text: string, params?: Record<string, string | number>): string {
  if (!params) return text;
  return text.replace(/\{(\w+)\}/g, (m, k) => (k in params ? String(params[k]) : m));
}

/** Traduce un texto escrito en español al idioma activo. */
export function t(es: string, params?: Record<string, string | number>): string {
  const dict = DICTS[i18n.lang];
  return fill(dict?.[es] ?? es, params);
}

/** Para plurales: tn(n, "1 mod", "{n} mods"). */
export function tn(n: number, one: string, many: string, params?: Record<string, string | number>): string {
  return t(n === 1 ? one : many, { n, ...params });
}

/** Locale para fechas y números (toLocaleString). */
export function locale(): string {
  return i18n.lang === "es" ? "es-CR" : "en-US";
}
