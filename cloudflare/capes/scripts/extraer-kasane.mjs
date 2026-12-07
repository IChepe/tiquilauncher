// Extrae las capas KASANE de los videos de animación exportados de Figma: una tira de 40
// fotogramas por capa, al tamaño nativo del arte (1 píxel = 1 cuadro de la cuadrícula).
//
//   FFMPEG=ruta/a/ffmpeg node scripts/extraer-kasane.mjs <carpeta-con-los-videos>
//
// Los videos son los 3 marcos del archivo de Figma (v3-2.mp4, v3-1051.mp4 y v3-1204.mp4),
// exportados a 10 fps y a la escala de ROOTS. Las posiciones del arte están en kasane-figma.json.
// Resultado: arte/kasane/<id>.png y arte/kasane/capas.json (luego: node scripts/generar-capas.mjs).
import { readFileSync, writeFileSync, mkdirSync } from "node:fs";
import { spawn } from "node:child_process";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { encodePng } from "./png.mjs";

const here = dirname(fileURLToPath(import.meta.url));
const [videoDir] = process.argv.slice(2);
const outDir = join(here, "..", "arte", "kasane");
const FFMPEG = process.env.FFMPEG || "ffmpeg";
const FRAMES = 40;
const ROOTS = {
  "3:2": { file: "v3-2.mp4", w: 1504, h: 2074, vw: 2858, vh: 3940, collection: "KASANE" },
  "3:1051": { file: "v3-1051.mp4", w: 936, h: 941, vw: 1872, vh: 1882, collection: "KASANE Noir" },
  "3:1204": { file: "v3-1204.mp4", w: 1620, h: 1922, vw: 3240, vh: 3844, collection: "KASANE Umbral" },
};
const rows = JSON.parse(readFileSync(join(here, "kasane-figma.json"), "utf8"));
const slug = (s) => s.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase().replace(/[^a-z0-9]+/g, "_").replace(/^_|_$/g, "");

const capes = rows.map(([root, label, series, cols, rws, x, y, w, h]) => {
  const [num, name] = label.split(" · ");
  return { root, num: Number(num), name, series, cols, rows: rws, x, y, g: w / cols, id: slug(name),
    px: Array.from({ length: FRAMES }, () => Buffer.alloc(cols * rws * 4)), bg: [] };
});
const ids = new Set(capes.map((c) => c.id));
if (ids.size !== capes.length) throw new Error("ids repetidos");

async function frames(root, onFrame) {
  const R = ROOTS[root], size = R.vw * R.vh * 3;
  const p = spawn(FFMPEG, ["-v", "error", "-i", join(videoDir, R.file), "-frames:v", String(FRAMES),
    "-vf", "scale=in_color_matrix=bt709:in_range=tv:out_range=pc,format=rgb24", "-f", "rawvideo", "-"]);
  let buf = Buffer.alloc(size), fill = 0, n = 0;
  for await (const chunk of p.stdout) {
    let off = 0;
    while (off < chunk.length) {
      const take = Math.min(size - fill, chunk.length - off);
      chunk.copy(buf, fill, off, off + take); fill += take; off += take;
      if (fill === size) { onFrame(n++, buf); fill = 0; }
    }
  }
  if (n !== FRAMES) throw new Error(`${root}: ${n} fotogramas`);
}

for (const root of Object.keys(ROOTS)) {
  const R = ROOTS[root], sx = R.vw / R.w, sy = R.vh / R.h;
  const mine = capes.filter((c) => c.root === root);
  const sample = (f, cx, cy) => { // promedio 3×3 alrededor del centro
    const vx = Math.round(cx * sx), vy = Math.round(cy * sy), s = [0, 0, 0];
    for (let dy = -1; dy <= 1; dy++) for (let dx = -1; dx <= 1; dx++) {
      const o = ((vy + dy) * R.vw + vx + dx) * 3; s[0] += f[o]; s[1] += f[o + 1]; s[2] += f[o + 2];
    }
    return s.map((v) => Math.round(v / 9));
  };
  await frames(root, (n, f) => {
    for (const c of mine) {
      if (n === 0) c.bg = sample(f, c.x - 3, c.y + c.rows * c.g / 2);
      const out = c.px[n], prev = n ? c.px[n - 1] : null;
      for (let j = 0; j < c.rows; j++) for (let i = 0; i < c.cols; i++) {
        const col = sample(f, c.x + (i + 0.5) * c.g, c.y + (j + 0.5) * c.g), o = (j * c.cols + i) * 4;
        // Estabiliza el ruido del video: si casi no cambió, se queda el color anterior.
        if (prev && Math.max(...col.map((v, k) => Math.abs(v - prev[o + k]))) <= 3) prev.copy(out, o, o, o + 4);
        else { out[o] = col[0]; out[o + 1] = col[1]; out[o + 2] = col[2]; out[o + 3] = 255; }
      }
    }
  });
  console.log(`✓ ${root}: ${mine.length} capas`);
}

mkdirSync(outDir, { recursive: true });
const meta = [];
for (const c of capes) {
  const area = c.cols * c.rows;
  // Lo que se ve del fondo de la tarjeta en todos los fotogramas es transparente (esquinas recortadas).
  // Solo lo conectado al borde: dentro del arte puede haber grises parecidos al fondo.
  const near = (p) => c.px.every((fr) => Math.abs(fr[p * 4] - c.bg[0]) + Math.abs(fr[p * 4 + 1] - c.bg[1]) + Math.abs(fr[p * 4 + 2] - c.bg[2]) <= 9);
  const seen = new Uint8Array(area), stack = [];
  for (let i = 0; i < c.cols; i++) stack.push(i, (c.rows - 1) * c.cols + i);
  for (let j = 0; j < c.rows; j++) stack.push(j * c.cols, j * c.cols + c.cols - 1);
  while (stack.length) {
    const p = stack.pop();
    if (seen[p] || !near(p)) continue;
    seen[p] = 1;
    for (const fr of c.px) fr[p * 4 + 3] = 0;
    const i = p % c.cols, j = (p - i) / c.cols;
    if (i > 0) stack.push(p - 1); if (i < c.cols - 1) stack.push(p + 1);
    if (j > 0) stack.push(p - c.cols); if (j < c.rows - 1) stack.push(p + c.cols);
  }
  writeFileSync(join(outDir, `${c.id}.png`), encodePng(c.cols, c.rows * FRAMES, Buffer.concat(c.px)));
  meta.push({ id: c.id, num: c.num, name: c.name, collection: ROOTS[c.root].collection, series: c.series, w: c.cols, h: c.rows });
}
writeFileSync(join(outDir, "capas.json"), JSON.stringify({ frames: FRAMES, frameMs: 100, capes: meta }, null, 1) + "\n");
console.log(`✓ ${meta.length} tiras en ${outDir}`);
