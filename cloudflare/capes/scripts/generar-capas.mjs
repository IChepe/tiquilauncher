// Genera las capas de TiquiLauncher (PNG 64×32, formato de capa de Minecraft) y el catálogo.
//
//   node scripts/generar-capas.mjs
//
// Cada diseño es la cara de afuera de la capa (10×16 píxeles), dibujada con letras.
// El script arma el resto: cara de adentro, bordes y las alas de la élitra.

import { writeFileSync, mkdirSync } from "node:fs";
import { deflateSync } from "node:zlib";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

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

// ---------- PNG mínimo ----------

const CRC_TABLE = Array.from({ length: 256 }, (_, n) => {
  let c = n;
  for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
  return c >>> 0;
});
function crc32(buf) {
  let c = 0xffffffff;
  for (const b of buf) c = CRC_TABLE[(c ^ b) & 0xff] ^ (c >>> 8);
  return (c ^ 0xffffffff) >>> 0;
}
function chunk(type, data) {
  const len = Buffer.alloc(4);
  len.writeUInt32BE(data.length);
  const td = Buffer.concat([Buffer.from(type), data]);
  const crc = Buffer.alloc(4);
  crc.writeUInt32BE(crc32(td));
  return Buffer.concat([len, td, crc]);
}
function png(w, h, rgba) {
  const raw = Buffer.alloc((w * 4 + 1) * h);
  for (let y = 0; y < h; y++) {
    raw[y * (w * 4 + 1)] = 0;
    rgba.copy(raw, y * (w * 4 + 1) + 1, y * w * 4, (y + 1) * w * 4);
  }
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(w, 0);
  ihdr.writeUInt32BE(h, 4);
  ihdr[8] = 8; // bits
  ihdr[9] = 6; // RGBA
  return Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
    chunk("IHDR", ihdr),
    chunk("IDAT", deflateSync(raw)),
    chunk("IEND", Buffer.alloc(0)),
  ]);
}

// ---------- Dibujo ----------

const hex = (h) => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16), 255];

function render(d) {
  const W = 64, H = 32;
  const img = Buffer.alloc(W * H * 4); // transparente
  const set = (x, y, c) => img.set(c, (y * W + x) * 4);
  const fill = (x0, y0, w, h, c) => {
    for (let y = y0; y < y0 + h; y++) for (let x = x0; x < x0 + w; x++) set(x, y, c);
  };
  const face = (x, y) => hex(d.palette[d.rows[y][x]]);
  for (const r of d.rows) if (r.length !== 10) throw new Error(`${d.id}: fila de ${r.length}`);
  if (d.rows.length !== 16) throw new Error(`${d.id}: ${d.rows.length} filas`);

  const edge = hex(d.edge), inside = hex(d.inside);
  // Capa: arriba (1,0) y abajo (11,0) 10×1; lados (0,1) y (11,1) 1×16; afuera (1,1) y adentro (12,1) 10×16.
  fill(1, 0, 10, 1, edge);
  fill(11, 0, 10, 1, edge);
  fill(0, 1, 1, 16, edge);
  fill(11, 1, 1, 16, edge);
  fill(12, 1, 10, 16, inside);
  for (let y = 0; y < 16; y++) for (let x = 0; x < 10; x++) set(1 + x, 1 + y, face(x, y));

  // Élitra (caja 10×20×2 en 22,0): arriba (24,0) y abajo (34,0) 10×2; lados (22,2) y (34,2) 2×20;
  // frente (24,2) y atrás (36,2) 10×20. El diseño se estira de 16 a 20 filas.
  fill(24, 0, 10, 2, edge);
  fill(34, 0, 10, 2, edge);
  fill(22, 2, 2, 20, edge);
  fill(34, 2, 2, 20, edge);
  for (let y = 0; y < 20; y++) {
    const sy = Math.floor((y * 16) / 20);
    for (let x = 0; x < 10; x++) {
      set(24 + x, 2 + y, face(x, sy));
      set(36 + x, 2 + y, face(9 - x, sy));
    }
  }
  return png(W, H, img);
}

const out = join(root, "public", "v1", "capes");
mkdirSync(out, { recursive: true });
for (const d of DESIGNS) {
  writeFileSync(join(out, `${d.id}.png`), render(d));
  console.log(`✓ ${d.id}.png — ${d.name}`);
}
const catalog = DESIGNS.map(({ id, name }) => ({ id, name }));
writeFileSync(
  join(root, "src", "capes.js"),
  `// Generado por scripts/generar-capas.mjs — no editar a mano.\nexport const CAPES = ${JSON.stringify(catalog, null, 2)};\n`,
);
console.log(`✓ src/capes.js (${catalog.length} capas)`);
