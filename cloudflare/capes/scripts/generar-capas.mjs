// Genera las capas de TiquiLauncher (formato de capa de Minecraft) y el catálogo.
//
//   node scripts/generar-capas.mjs
//
// Dos fuentes:
// - DESIGNS: capas de Costa Rica, la cara de afuera (10×16) dibujada con letras.
// - arte/kasane: capas animadas KASANE, una tira de fotogramas por capa (ver extraer-kasane.mjs).
//
// Una textura de capa mide 64·s × 32·s (s = escala, 1 = vanilla). El script arma todo a partir
// de la cara de afuera: cara de adentro, bordes y las alas de la élitra.
//
// Archivos por capa en public/v1/capes:
//   <id>.png       64×32, para el mod 1.0 (las HD se reducen)
//   <id>.hd.png    textura completa a su escala (primer fotograma)
//   <id>.anim.png  solo si es animada: las caras de afuera (10s × 16s) una debajo de otra

import { writeFileSync, mkdirSync, readFileSync, readdirSync, rmSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { decodePng, encodePng } from "./png.mjs";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");

const DESIGNS = [
  {
    id: "bandera",
    name: "Bandera tica",
    edge: "#001f5c",
    inside: "#0a2f73",
    palette: { b: "#002b7f", w: "#ffffff", r: "#ce1126" },
    rows: [
      "bbbbbbbbbb", "bbbbbbbbbb", "bbbbbbbbbb",
      "wwwwwwwwww", "wwwwwwwwww",
      "rrrrrrrrrr", "rrrrrrrrrr", "rrrrrrrrrr", "rrrrrrrrrr", "rrrrrrrrrr", "rrrrrrrrrr",
      "wwwwwwwwww", "wwwwwwwwww",
      "bbbbbbbbbb", "bbbbbbbbbb", "bbbbbbbbbb",
    ],
  },
  {
    id: "rana",
    name: "Rana de ojos rojos",
    edge: "#1f5e2a",
    inside: "#2b7d38",
    palette: { g: "#3aa14a", d: "#2b7d38", r: "#e0262a", k: "#111111", w: "#f5f0d0", b: "#2f5fd0", o: "#f08a24" },
    rows: [
      "dddddddddd",
      "dggggggggd",
      "grrrggrrrg",
      "grkrggrkrg",
      "grkrggrkrg",
      "grrrggrrrg",
      "gggggggggg",
      "ggddddddgg",
      "gggggggggg",
      "bgwwwwwwgb",
      "bgwwwwwwgb",
      "bgwwwwwwgb",
      "ggwwwwwwgg",
      "gggggggggg",
      "oogggggoog",
      "ooddddddoo",
    ],
  },
  {
    id: "arenal",
    name: "Volcán Arenal",
    edge: "#2a3a2a",
    inside: "#3b4a3b",
    palette: {
      p: "#5b3a8c", o: "#e86a3a", y: "#ffb35c", L: "#ffd24a", l: "#ff4a1c",
      m: "#4a4f45", n: "#3b6b3a", N: "#2a5a2a",
    },
    rows: [
      "pppppppppp",
      "pppppppppp",
      "oooooooooo",
      "ooooLLoooo",
      "yyyLllLyyy",
      "yyymlLmyyy",
      "yymmlmmmyy",
      "ymmmlmmmmy",
      "mmmmllmmmm",
      "mmmmmlmmmm",
      "nmmmmlmmmn",
      "nnmmmllmnn",
      "nnnmmmlnnn",
      "nnnnnnlnnn",
      "nnnnnnnnnn",
      "NNNNNNNNNN",
    ],
  },
  {
    id: "carreta",
    name: "Carreta de Sarchí",
    edge: "#7a1f16",
    inside: "#962a1f",
    palette: { R: "#c0392b", Y: "#f4c542", B: "#1f5fbf", W: "#ffffff", O: "#f08a24", G: "#2e8b57" },
    rows: [
      "RRRRRRRRRR",
      "YRYRYRYRYR",
      "RRRRRRRRRR",
      "RRRYYYYRRR",
      "RRYOBBOYRR",
      "RYOBWWBOYR",
      "RYBWGGWBYR",
      "RYBWGGWBYR",
      "RYOBWWBOYR",
      "RRYOBBOYRR",
      "RRRYYYYRRR",
      "RRRRRRRRRR",
      "GRGRGRGRGR",
      "RRRRRRRRRR",
      "RRRRYYRRRR",
      "RRRRRRRRRR",
    ],
  },
  {
    id: "tucan",
    name: "Tucán",
    edge: "#0b0b0b",
    inside: "#1c1c1c",
    palette: { K: "#151515", W: "#f5f5f0", Y: "#ffd21f", O: "#ff8a1f", G: "#4caf50", R: "#e53935", B: "#3b6fd8" },
    rows: [
      "KKKKKKKKKK",
      "KKKKKKKKKK",
      "KKBBBKKKKK",
      "KKBKBGGGGK",
      "KKBBBYYYYG",
      "KKKWYYYYOO",
      "KKWWOOOOOR",
      "KKWWWOORRK",
      "KKWWWWKKKK",
      "KKWWWWKKKK",
      "KKKWWKKKKK",
      "KKKRRKKKKK",
      "KKKKKKKKKK",
      "KKKKKKKKKK",
      "KKKKKKKKKK",
      "KKKKKKKKKK",
    ],
  },
  {
    id: "guaria",
    name: "Guaria morada",
    edge: "#1f5a28",
    inside: "#2a6a32",
    palette: { g: "#2f7d3a", G: "#3d9a48", P: "#8e3fbf", p: "#b56be0", L: "#e0b3ff", Y: "#ffe14d", W: "#ffffff" },
    rows: [
      "gGgGgGgGgG",
      "GgGgGgGgGg",
      "gGgpPPpgGg",
      "GgpPLLPpgG",
      "gpPLLLLPpg",
      "pPPLYYLPPp",
      "pPLYWWYLPp",
      "pPPLYYLPPp",
      "gpPPLLPPpg",
      "GgpPPPPpgG",
      "gGgpPPpgGg",
      "GgGgggGgGg",
      "gGgGggGgGg",
      "GgGgggGgGg",
      "gGgGgGgGgG",
      "GgGgGgGgGg",
    ],
  },
];

// ---------- Dibujo ----------

const hex = (h) => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16), 255];

/** Textura completa de escala s. face(x, y) da el color de la cara de afuera (10s × 16s). */
export function texture(s, face, edge, inside) {
  const W = 64 * s, H = 32 * s;
  const img = Buffer.alloc(W * H * 4); // transparente
  const set = (x, y, c) => img.set(c, (y * W + x) * 4);
  const fill = (x0, y0, w, h, c) => {
    for (let y = y0 * s; y < (y0 + h) * s; y++) for (let x = x0 * s; x < (x0 + w) * s; x++) set(x, y, c);
  };
  // Capa: arriba (1,0) y abajo (11,0) 10×1; lados (0,1) y (11,1) 1×16; afuera (1,1) y adentro (12,1) 10×16.
  fill(1, 0, 10, 1, edge);
  fill(11, 0, 10, 1, edge);
  fill(0, 1, 1, 16, edge);
  fill(11, 1, 1, 16, edge);
  fill(12, 1, 10, 16, inside);
  for (let y = 0; y < 16 * s; y++) for (let x = 0; x < 10 * s; x++) set(s + x, s + y, face(x, y));
  // Élitra (caja 10×20×2 en 22,0): arriba (24,0) y abajo (34,0) 10×2; lados (22,2) y (34,2) 2×20;
  // frente (24,2) y atrás (36,2) 10×20. La cara se estira de 16 a 20 filas.
  fill(24, 0, 10, 2, edge);
  fill(34, 0, 10, 2, edge);
  fill(22, 2, 2, 20, edge);
  fill(34, 2, 2, 20, edge);
  for (let y = 0; y < 20 * s; y++) {
    const sy = Math.floor((y * 16) / 20);
    for (let x = 0; x < 10 * s; x++) {
      set(24 * s + x, 2 * s + y, face(x, sy));
      set(36 * s + x, 2 * s + y, face(10 * s - 1 - x, sy));
    }
  }
  return { w: W, h: H, data: img };
}

/** Reduce una cara 10s×16s a 10×16 promediando cada bloque de s×s. */
function shrink(s, face) {
  return (x, y) => {
    const t = [0, 0, 0];
    for (let dy = 0; dy < s; dy++) for (let dx = 0; dx < s; dx++) {
      const c = face(x * s + dx, y * s + dy);
      t[0] += c[0]; t[1] += c[1]; t[2] += c[2];
    }
    return [...t.map((v) => Math.round(v / (s * s))), 255];
  };
}

const out = join(root, "public", "v1", "capes");
mkdirSync(out, { recursive: true });
// Las de los países (International Update) y los exclusivos (x_…) no se tocan.
for (const f of readdirSync(out)) if (!/^(?:ar|bo|br|cl|co|cr|cu|ec|sv|gt|ht|hn|mx|ni|pa|py|pe|pr|do|uy|ve)_/.test(f) && !f.startsWith("x_")) rmSync(join(out, f));
const write = (name, t) => writeFileSync(join(out, name), encodePng(t.w, t.h, t.data));
const catalog = [];

// Costa Rica (escala 1, sin animación)
for (const d of DESIGNS) {
  for (const r of d.rows) if (r.length !== 10) throw new Error(`${d.id}: fila de ${r.length}`);
  if (d.rows.length !== 16) throw new Error(`${d.id}: ${d.rows.length} filas`);
  const t = texture(1, (x, y) => hex(d.palette[d.rows[y][x]]), hex(d.edge), hex(d.inside));
  write(`${d.id}.png`, t);
  write(`${d.id}.hd.png`, t);
  catalog.push({ id: d.id, name: d.name, collection: "Costa Rica", scale: 1, frames: 1 });
}

// KASANE (animadas). El arte se agranda a la cara de la escala elegida y se centra.
const ART = join(root, "arte", "kasane");
const kasane = JSON.parse(readFileSync(join(ART, "capas.json"), "utf8"));
const LAYOUT = { "20x32": { s: 2, k: 1 }, "35x56": { s: 7, k: 2 }, "32x52": { s: 7, k: 2 } };

/** Color más frecuente de una lista de píxeles RGBA (opacos). */
function mode(pixels) {
  const n = new Map();
  for (const p of pixels) if (p[3]) n.set(p.join(), (n.get(p.join()) || 0) + 1);
  const best = [...n].sort((a, b) => b[1] - a[1])[0];
  return best ? best[0].split(",").map(Number) : [16, 16, 20, 255];
}

for (const c of kasane.capes) {
  const L = LAYOUT[`${c.w}x${c.h}`];
  if (!L) throw new Error(`${c.id}: cuadrícula ${c.w}×${c.h} sin escala`);
  const { s, k } = L, N = kasane.frames, FW = 10 * s, FH = 16 * s;
  const strip = decodePng(readFileSync(join(ART, `${c.id}.png`)));
  if (strip.w !== c.w || strip.h !== c.h * N) throw new Error(`${c.id}: tira de ${strip.w}×${strip.h}`);
  const px = (f, x, y) => { const o = ((f * c.h + y) * c.w + x) * 4; return [...strip.data.subarray(o, o + 4)]; };

  // Bordes: el color más común del contorno del arte. Adentro: el fondo del arte, oscurecido.
  const ring = [];
  for (let x = 0; x < c.w; x++) ring.push(px(0, x, 0), px(0, x, c.h - 1));
  for (let y = 0; y < c.h; y++) ring.push(px(0, 0, y), px(0, c.w - 1, y));
  const edge = mode(ring);
  const all = [];
  for (let y = 0; y < c.h; y++) for (let x = 0; x < c.w; x++) all.push(px(0, x, y));
  const inside = [...mode(all).slice(0, 3).map((v) => Math.round(v * 0.75)), 255];

  const ox = (FW - c.w * k) / 2, oy = (FH - c.h * k) / 2;
  if (ox < 0 || oy < 0 || ox % 1 || oy % 1) throw new Error(`${c.id}: no cabe en la cara`);
  const face = (f) => (x, y) => {
    const ax = Math.floor((x - ox) / k), ay = Math.floor((y - oy) / k);
    if (x < ox || y < oy || ax >= c.w || ay >= c.h) return edge;
    const p = px(f, ax, ay);
    return p[3] ? p : edge;
  };

  write(`${c.id}.png`, texture(1, shrink(s, face(0)), edge, inside));
  write(`${c.id}.hd.png`, texture(s, face(0), edge, inside));
  const anim = Buffer.alloc(FW * FH * N * 4);
  for (let f = 0; f < N; f++) {
    const fc = face(f);
    for (let y = 0; y < FH; y++) for (let x = 0; x < FW; x++) anim.set(fc(x, y), ((f * FH + y) * FW + x) * 4);
  }
  write(`${c.id}.anim.png`, { w: FW, h: FH * N, data: anim });
  catalog.push({ id: c.id, name: c.name, collection: c.collection, series: c.series, scale: s, frames: N, frameMs: kasane.frameMs });
}

writeFileSync(
  join(root, "src", "capes.js"),
  `// Generado por scripts/generar-capas.mjs — no editar a mano.\nexport const CAPES = ${JSON.stringify(catalog, null, 1)};\n`,
);
console.log(`✓ ${catalog.length} capas en public/v1/capes y src/capes.js`);
