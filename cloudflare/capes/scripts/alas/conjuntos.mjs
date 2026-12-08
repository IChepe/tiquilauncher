// Las 122 alas de TiquiLauncher: una por cada capa, haciendo conjunto (mismo id, mismos colores
// y el mismo tema). Los colores base salen de la capa (ver paleta.mjs); aquí se elige la forma,
// el nivel de detalle (1 simple · 2 medio · 3 detallado), los efectos y las partículas.
//
// Cada entrada es { family, det, … } o una función (paleta) → { … } cuando hace falta usar
// los colores de la capa para armar otros (por ejemplo los plateados de KASANE Umbral).

import { mix, rgb, shade } from "./raster.mjs";
import { hex } from "./paleta.mjs";

const H = (c) => hex(c);
/** Plata de KASANE Umbral: tonos claros de la línea de la capa. */
const silver = (P, k = 0) => H(shade(rgb(P.light), k));

// Partículas frecuentes
const chispa = (color, n = 14) => ({ type: "chispa", color, n });
const brasa = (color, n = 16) => ({ type: "brasa", color, n });
const petalo = (color, n = 16) => ({ type: "petalo", color, n });
const hoja = (color, n = 10) => ({ type: "hoja", color, n });
const nieve = (color = "#ffffff", n = 18) => ({ type: "nieve", color, n });
const luciernaga = (color, n = 16) => ({ type: "luciernaga", color, n });
const estrella = (color, n = 16) => ({ type: "estrella", color, n });
const burbuja = (color, n = 8) => ({ type: "burbuja", color, n });
const pixel = (color, n = 16) => ({ type: "pixel", color, n });

/** Hojas plateadas sobre negro (Herbario de sombra). */
const plata = (extra) => (P) => ({
  family: "hojas",
  backing: true,
  leafCol: [silver(P, -0.35), silver(P, 0.25)],
  bone: silver(P, -0.5),
  ...extra,
});
/** Relicario: alas de hueso plateado con un dije colgando. */
const reliquia = (charm, det = 3, extra = {}) => (P) => ({
  family: "hueso",
  det,
  count: 8 + (charm.length % 4),
  span: 0.75 + (charm.charCodeAt(0) % 5) * 0.06,
  negativo: true,
  charm,
  bone: silver(P, 0.2),
  charmColor: silver(P, 0.3),
  part: chispa(silver(P, 0.4), 8),
  ...extra,
});

export const CONJUNTOS = {
  // ---------- Costa Rica ----------
  bandera: {
    family: "plumas", det: 3,
    ramp: ["#002b7f", "#ffffff", "#ce1126", "#ffffff", "#002b7f"],
    cov: ["#ffffff", "#dfe4ee"], mar: ["#ce1126", "#a00c1d"], bone: "#ffffff", band: null,
    fx: { shimmer: "#ffffff" },
  },
  rana: {
    family: "membrana", det: 3, memb: ["#4fc25e", "#3aa14a", "#276e32"],
    bone: "#f28c28", claw: "#e54328", veins: "#4a7bd1", scallop: 0.35,
  },
  arenal: { family: "llamas", det: 3, fire: ["#f25d2d", "#ffba58"], core: "#fff2c0", part: brasa("#ffba58", 20) },
  carreta: {
    family: "abanico", det: 3, pattern: "damasco", fabric: ["#c0392b", "#f08a24"],
    ink: "#f7d26d", rib: "#257292", tassel: "#257292",
  },
  tucan: {
    family: "plumas", det: 2, tip: "point",
    pri: ["#202020", "#0a0a0a"], cov: ["#151515", "#2a2a2a"], mar: ["#f7bc7a", "#f99224"],
    band: "#4288a4", bone: "#f99224",
  },
  guaria: {
    family: "petalos", det: 3, pri: ["#8e3fbf", "#b56be0"], cov: ["#ebc6ce", "#b56be0"],
    mar: ["#f5e36a", "#ebc6ce"], stamen: "#f5e36a", bone: "#2f7d3a", part: petalo("#ebc6ce", 10),
  },

  // ---------- KASANE · Edición especial ----------
  torii_carmesi: {
    family: "plumas", det: 3, tip: "point", pri: ["#f58a65", "#643043"], trim: "#fdcf98",
    fx: { edgeGlow: "#fdcf98" }, part: chispa("#fdcf98"),
  },
  grulla_de_jade: {
    family: "plumas", det: 3, pri: ["#d5e3c7", "#132432"], cov: ["#ffffff", "#d5e3c7"],
    mar: ["#62aba6", "#62aba6"], band: "#132432", part: hoja("#62aba6", 8), fx: { shimmer: "#ffffff" },
  },
  fuji_al_alba: { family: "cristal", det: 3, fx: { shimmer: "#efa98d" }, part: nieve("#f2e0c4") },
  koi_dorado: { family: "aleta", det: 3, fin: ["#e1834f", "#ffecc1"], scales: "#ffecc1", dither: true, part: burbuja("#ffecc1") },
  kitsune_de_marfil: { family: "llamas", det: 3, fire: ["#bd8686", "#fee6c6"], part: brasa("#ffe6c6"), glowAll: true },
  lluvia_de_sakura: { family: "petalos", det: 3, pri: ["#a67793", "#fac4bf"], part: petalo("#fac4bf", 20) },
  fuego_de_papel: {
    family: "plumas", det: 3, tip: "split", pri: ["#fce5b7", "#e08451"],
    fx: { flicker: true, edgeGlow: "#ffb070" }, part: brasa("#e08451"),
  },
  marea_lunar: { family: "aleta", det: 3, fin: ["#2a3c68", "#b2a2dd"], ray: "#f0e5fc", fx: { shimmer: "#f0e5fc" }, part: burbuja("#f0e5fc") },
  noche_de_luciernagas: {
    family: "insecto", det: 3, kind: "polilla", wing: ["#203328", "#80a17f"], border: 2,
    eyes: "#d4d6a3", part: luciernaga("#e8ff8a", 20),
  },
  humo_violeta: { family: "humo", det: 3, smoke: ["#896d91", "#bfa3ba", "#fae9d7"], part: chispa("#fae9d7", 10) },

  // ---------- KASANE · Jardines de primavera ----------
  ciruela_en_flor: { family: "petalos", det: 2, pri: ["#bd7d83", "#f2c2b3"], part: petalo("#f2c2b3", 12) },
  brote_de_bambu: { family: "hojas", leaf: "leaf", leafW: 5, det: 2, leafCol: ["#334b3a", "#a2a064"], part: hoja("#a2a064", 8) },
  camino_de_te: { family: "hojas", leaf: "leaf", det: 3, leafCol: ["#315645", "#7ea185"], part: hoja("#d2d3a0", 8) },
  loto_rosa: {
    family: "petalos", det: 3, tip: "point", pri: ["#e8a890", "#fff0e0"], cov: ["#f4cc9a", "#e8a890"],
    stamen: "#f4cc9a", part: chispa("#fff0e0", 10),
  },
  carpa_entre_juncos: { family: "aleta", det: 2, fin: ["#2e7683", "#d6e4c7"], scales: "#61aca7" },
  abanico_de_seda: { family: "abanico", det: 3, pattern: "nubes", fabric: ["#5a424b", "#de9971"], ink: "#f8cb96", tassel: "#f6c287" },
  lirio_de_estanque: {
    family: "petalos", det: 2, tip: "point", pri: ["#3d4f6b", "#a7b2a2"], cov: ["#ffe6ca", "#a7b2a2"],
    part: chispa("#ffe6ca", 8),
  },
  jardin_de_piedra: { family: "plumas", det: 1, pri: ["#4c4e36", "#2f2d25"], cov: ["#736f48", "#4c4e36"], bone: "#b9b288" },
  polen_dorado: { family: "insecto", det: 2, wing: ["#91704a", "#f4dca8"], border: 1, part: chispa("#f4dca8", 22) },
  campana_de_viento: (P) => ({ family: "hueso", det: 2, charm: "campana", bone: "#dac1c9", charmColor: "#dac1c9", part: chispa("#dac1c9", 8) }),

  // ---------- KASANE · Montaña y marea ----------
  fuji_nevado: { family: "cristal", det: 3, part: nieve() },
  ola_esmeralda: { family: "aleta", det: 3, fin: ["#314c66", "#83aeaf"], ray: "#e8e1c5", wave: 3, part: burbuja("#e8e1c5") },
  islas_de_niebla: { family: "humo", det: 2, smoke: ["#214359", "#699ab3", "#cbd0c0"] },
  cascada_azul: { family: "plumas", det: 2, tip: "point", pri: ["#5a82b2", "#cedbda"], fx: { shimmer: "#ffffff" }, part: nieve("#cedbda", 14) },
  puerto_bermellon: { family: "membrana", det: 2, memb: ["#e0925a", "#c06a45", "#653934"], bone: "#fedeab", pattern: "rayas" },
  grulla_sobre_el_mar: { family: "plumas", det: 2, pri: ["#eed3b8", "#3d4f6b"], cov: ["#ffffff", "#eed3b8"], band: "#3d4f6b" },
  nieve_temprana: { family: "plumas", det: 1, pri: ["#e5d3cc", "#b7a2ad"], cov: ["#ffffff", "#e5d3cc"], part: nieve() },
  coral_del_alba: { family: "hojas", leaf: "espiga", det: 2, leafCol: ["#bd7d82", "#e8ada4"], bone: "#8e5767", part: burbuja("#e8ada4", 6) },
  cometa_marina: { family: "plumas", det: 2, tip: "split", pri: ["#f7d2a5", "#355467"], fx: { edgeGlow: "#f4cb97" }, part: estrella("#f4cb97") },
  ultima_luz: { family: "plumas", det: 3, ramp: ["#31466b", "#6b7d9f", "#f4ba9a"], fx: { shimmer: "#f4ba9a" }, part: chispa("#f4ba9a") },

  // ---------- KASANE · Faroles de medianoche ----------
  festival_de_verano: { family: "abanico", det: 3, pattern: "puntos", fabric: ["#653934", "#e49a65"], ink: "#fedda8", tassel: "#f0ae73", part: brasa("#f0ae73", 10) },
  callejon_indigo: { family: "abanico", det: 2, pattern: "rayas", fabric: ["#19203a", "#5a6da7"], ink: "#dbc8e2" },
  pagoda_al_ocaso: { family: "plumas", det: 2, tip: "point", pri: ["#e6bba5", "#593b54"], part: chispa("#e6bba5", 8) },
  sello_de_tinta: { family: "humo", det: 2, smoke: ["#6b534d", "#a95647", "#e8b477"] },
  paraguas_de_papel: { family: "abanico", det: 3, pattern: "asanoha", fabric: ["#383f62", "#9e95b9"], ink: "#fac4a0", count: 11 },
  farol_de_cobre: { family: "membrana", det: 2, memb: ["#f5d6a0", "#d5a166", "#5c4733"], veins: "#fff2c8", fx: { pulse: "#fff2c8" }, part: brasa("#f5d6a0", 8) },
  puente_rojo: { family: "plumas", det: 2, pri: ["#f57c59", "#643043"], cov: ["#fcce9a", "#f57c59"] },
  fuegos_del_rio: { family: "plumas", det: 3, tip: "split", pri: ["#3a3252", "#211e36"], cov: ["#7a5a70", "#3a3252"], fx: { edgeGlow: "#f9a78d" }, part: chispa("#ff8473", 26) },
  taberna_de_papel: { family: "abanico", det: 2, pattern: "sashiko", fabric: ["#5a424b", "#dd9971"], ink: "#fbdcb2" },
  cometa_de_feria: { family: "plumas", det: 2, tip: "point", pri: ["#efba72", "#b25b48"], band: "#eba955", part: chispa("#eba955", 8) },

  // ---------- KASANE · Archivo sobrenatural ----------
  nekomata: { family: "llamas", det: 3, fire: ["#78546a", "#fdcead"], part: brasa("#fdcead"), glowAll: true },
  oni_escarlata: { family: "membrana", det: 3, memb: ["#aa4a47", "#643043", "#322030"], spikes: true, ragged: 0.3, flames: ["#ff5a2a", "#ffb471", "#fff2c0"] },
  kitsune_del_bosque: { family: "llamas", det: 2, fire: ["#4e8069", "#eeecc4"], part: brasa("#eeecc4", 12), glowAll: true },
  portal_de_niebla: { family: "humo", det: 3, smoke: ["#6c708d", "#c1abae", "#e2ccbf"], part: estrella("#e2ccbf", 10) },
  yurei_de_nieve: { family: "humo", det: 2, smoke: ["#95b2ca", "#ecebd9", "#ffffff"], eyesGlow: "#314d7b", part: nieve() },
  cuervo_lunar: { family: "plumas", det: 3, tip: "point", pri: ["#383f62", "#1f233a"], cov: ["#696596", "#383f62"], mar: ["#696596", "#696596"], fx: { edgeGlow: "#fccdab" }, part: estrella("#fccdab", 10) },
  joya_de_dragon: { family: "membrana", det: 3, memb: ["#2e7683", "#224154", "#132432"], spikes: true, veins: "#d7e1c2", part: chispa("#d7e1c2", 16) },
  espiritu_del_rio: { family: "aleta", det: 3, fin: ["#214359", "#cacfbf"], dither: true, fx: { shimmer: "#ffffff" }, part: burbuja("#cacfbf") },
  baku_del_sueno: { family: "humo", det: 2, smoke: ["#5c4b6b", "#dcbbca", "#fff0d8"], part: estrella("#fff0d8", 12) },
  fuego_errante: { family: "llamas", det: 2, fire: ["#dba395", "#fee0b7"], part: brasa("#fee0b7", 12) },

  // ---------- KASANE · Tejidos del taller ----------
  olas_seigaiha: { family: "abanico", det: 3, pattern: "seigaiha", fabric: ["#314d7b", "#9ebbc9"], ink: "#daddd0", tassel: "#daddd0" },
  lino_asanoha: { family: "abanico", det: 2, pattern: "asanoha", fabric: ["#4c4e36", "#d9c692"], ink: "#e9d3a1" },
  damasco_de_ciruela: { family: "abanico", det: 3, pattern: "damasco", fabric: ["#533646", "#8e5767"], ink: "#e1ad9d", tassel: "#e1ad9d" },
  escamas_de_cobre: { family: "abanico", det: 3, pattern: "escamas", fabric: ["#a1583d", "#d68658"], ink: "#ffe3af", fx: { shimmer: "#ffe3af" } },
  trama_de_bambu: { family: "abanico", det: 2, pattern: "bambu", fabric: ["#334b3a", "#b6ad73"], ink: "#e9d3a2" },
  ajedrez_anil: { family: "abanico", det: 2, pattern: "ajedrez", fabric: ["#2a3c68", "#cab4ce"], ink: "#e8d4e7" },
  nubes_de_seda: { family: "abanico", det: 2, pattern: "nubes", fabric: ["#5b4d70", "#f9abac"], ink: "#fdd3bd" },
  veta_de_madera: { family: "abanico", det: 3, pattern: "madera", fabric: ["#5c4733", "#91704a"], ink: "#e0b279", rib: "#2e2924" },
  puntada_sashiko: { family: "abanico", det: 3, pattern: "sashiko", fabric: ["#224154", "#347c87"], ink: "#b8d0b6" },
  hexagonos_de_jade: { family: "abanico", det: 2, pattern: "hex", fabric: ["#314c66", "#a3bbac"], ink: "#e4dbb9" },

  // ---------- KASANE Noir ----------
  camelia_de_ceniza: { family: "petalos", det: 3, pri: ["#4d4f5c", "#c5c6cf"], cov: ["#858998", "#c5c6cf"], part: petalo("#858998", 12) },
  polilla_lunar: { family: "insecto", det: 3, kind: "polilla", wing: ["#1a1a22", "#535564"], border: 1, borderColor: "#b3b4c0", eyes: "#b3b4c0", part: chispa("#b3b4c0", 10) },
  lirio_espectral: { family: "petalos", det: 3, tip: "point", pri: ["#1a1a22", "#575966"], cov: ["#575966", "#c6c7cf"], fx: { edgeGlow: "#c6c7cf" } },
  contacto_cero: { family: "glitch", det: 3, glitch: "#c3c1bb" },
  eclipse_03: { family: "membrana", det: 3, memb: ["#1a1a22", "#0a090e", "#6c6b74"], bone: "#bdb9a2", fx: { edgeGlow: "#bdb9a2" }, part: estrella("#bdb9a2") },
  senal_fantasma: { family: "glitch", det: 2, glitch: "#cccccb" },

  // ---------- KASANE Umbral · Herbario de sombra ----------
  semilla_al_viento: plata({ leaf: "diente", det: 2, part: { type: "petalo", color: "#dfe6e0", n: 10 } }),
  helecho_fosil: plata({ leaf: "helecho", det: 3 }),
  ginkgo_de_escarcha: plata({ leaf: "ginkgo", det: 3, part: nieve("#dfe6e0", 12) }),
  setas_de_humo: { family: "humo", det: 2, smoke: ["#2a302d", "#5a645e", "#89958c"] },
  cardo_lunar: plata({ leaf: "leaf", leafW: 5, det: 3, part: chispa("#c8d2c8", 8) }),
  capsulas_de_opio: plata({ leaf: "ginkgo", det: 2 }),
  algodon_de_invierno: plata({ leaf: "diente", det: 3, part: nieve() }),
  hiedra_ceniza: plata({ leaf: "leaf", leafW: 9, det: 2 }),
  raiz_suspendida: (P) => ({ family: "hueso", det: 2, negativo: true, bone: silver(P, 0.1) }),
  espiga_de_niebla: plata({ leaf: "espiga", det: 2, part: chispa("#c8d2c8", 8) }),

  // ---------- KASANE Umbral · Fauna de medianoche ----------
  lince_boreal: { family: "plumas", det: 3, tip: "point", negativo: true },
  vibora_de_sal: { family: "membrana", det: 3, negativo: true, pattern: "escamas" },
  ciervo_de_bruma: (P) => ({ family: "hueso", det: 3, negativo: true, bone: silver(P, 0.2), part: nieve("#d8e2ec", 12) }),
  murcielago_blanco: { family: "membrana", det: 3, memb: ["#c5d2e0", "#8494a5", "#5a6878"], bone: "#ffffff", claw: "#ffffff" },
  rastro_de_lobo: { family: "plumas", det: 2, tip: "split", negativo: true },
  medusa_artica: { family: "aleta", det: 3, negativo: true, lobe: 8, part: burbuja("#b0c0cd") },
  nautilo_fosil: (P) => ({ family: "aleta", det: 2, negativo: true, scales: silver(P, 0.2) }),
  escarabajo_de_luz: { family: "insecto", det: 3, negativo: true, part: luciernaga("#cfe0ff", 14) },
  buho_de_insomnio: { family: "plumas", det: 3, negativo: true, part: chispa("#8896a5", 6) },
  liebre_polar: { family: "plumas", det: 1, pri: ["#ffffff", "#b6c5d1"], cov: ["#ffffff", "#dde6ee"], bone: "#ffffff" },

  // ---------- KASANE Umbral · Relicario de plata ----------
  arena_quieta: reliquia("arena"),
  llave_de_cuarzo: reliquia("llave"),
  campana_muda: reliquia("campana", 2),
  norte_perdido: reliquia("brujula"),
  espejo_velado: reliquia("espejo", 2),
  eslabon_roto: reliquia("cadena", 2),
  caliz_de_estano: reliquia("caliz"),
  vela_de_vigilia: reliquia("vela", 3, { part: brasa("#ffcf7a", 8) }),
  corona_hueca: reliquia("corona"),
  tomo_sellado: reliquia("libro", 2),

  // ---------- KASANE Umbral · Paisajes en negativo ----------
  faro_de_la_orilla: { family: "plumas", det: 2, negativo: true, fx: { pulse: "#a2acbb" }, part: chispa("#dbe4f0", 8) },
  dolmen_de_hielo: { family: "cristal", det: 2, negativo: true },
  canon_de_ceniza: { family: "humo", det: 2, smoke: ["#3a4252", "#525d72", "#a9b1bf"], part: brasa("#a9b1bf", 10) },
  observatorio_norte: { family: "membrana", det: 2, negativo: true, part: estrella("#dbe4f0") },
  grieta_del_glaciar: { family: "cristal", det: 3, part: nieve() },
  viaducto_vacio: { family: "abanico", det: 2, negativo: true, pattern: "rayas" },
  cristal_con_lluvia: { family: "cristal", det: 2, part: nieve("#929cae", 22) },
  dunas_de_grafito: { family: "plumas", det: 1, negativo: true },
  gruta_de_escarcha: { family: "cristal", det: 3, part: chispa("#ffffff", 16) },
  crater_blanco: { family: "membrana", det: 1, negativo: true },

  // ---------- KASANE Umbral · Ruido de señal ----------
  cinta_magnetica: { family: "glitch", det: 2 },
  antena_caida: (P) => ({ family: "hueso", det: 2, negativo: true, bone: silver(P, 0.2), part: pixel(P.accent, 10) }),
  sector_danado: { family: "glitch", det: 3 },
  monitor_sin_canal: (P) => ({ family: "glitch", det: 2, part: pixel(P.light, 14) }),
  cursor_perdido: { family: "glitch", det: 1 },
  pico_de_voltaje: (P) => ({ family: "membrana", det: 3, negativo: true, veins: P.accent, part: pixel(P.accent, 12), glowLayers: 4 }),
  cubo_fuera_de_fase: { family: "glitch", det: 3 },
  reloj_desfasado: reliquia("reloj", 3, { part: pixel("#9a8d66", 10) }),
  codigo_ilegible: (P) => ({ family: "glitch", det: 2, part: pixel(P.accent, 14) }),
  bucle_imposible: { family: "glitch", det: 3, fx: { pulse: "#f1d88a" } },
};

/** Cómo aletean según la familia. */
export const FLAP = {
  plumas: "bird", petalos: "bird", llamas: "bird", humo: "hover", hojas: "bird", aleta: "hover",
  membrana: "bat", insecto: "flutter", cristal: "hover", abanico: "hover", hueso: "bat", glitch: "bird",
};
