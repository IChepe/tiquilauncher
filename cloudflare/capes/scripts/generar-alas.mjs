// Genera las alas de TiquiLauncher (TiquiWings) y su catálogo: una por cada capa, haciendo conjunto.
//
//   node scripts/generar-alas.mjs [hoja.png]
//
// Por cada capa de src/capes.js toma su paleta (scripts/alas/paleta.mjs) y el diseño que le toca
// (scripts/alas/conjuntos.mjs) y escribe public/v1/wings/<id>.png: el ala derecha vista desde atrás
// (raíz a la izquierda), con sus capas de profundidad una al lado de la otra (64 px cada una:
// 0 = la más pegada a la espalda, 2 = la de afuera, 3 = partículas y brillos) y los fotogramas uno
// debajo del otro. También <id>.preview.png (las dos alas unidas, para la tienda) y src/wings.js.
// Si se pasa una ruta, arma ahí una hoja con todas para revisarlas.

import { existsSync, mkdirSync, readdirSync, unlinkSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";
import { encodePng as encodeRaw } from "./png.mjs";
import { Canvas } from "./alas/raster.mjs";
import { H, JOINT, ROOT, W, flatten, render } from "./alas/motor.mjs";
import { capePalette } from "./alas/paleta.mjs";
import { CONJUNTOS, FLAP } from "./alas/conjuntos.mjs";

const encodePng = (w, h, px) => encodeRaw(w, h, Buffer.from(px.buffer, px.byteOffset, px.byteLength));
const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const { CAPES } = await import(pathToFileURL(join(root, "src", "capes.js")).href);
const capesDir = join(root, "public", "v1", "capes");
const outDir = join(root, "public", "v1", "wings");
mkdirSync(outDir, { recursive: true });
for (const f of readdirSync(outDir)) if (!/^(?:ar|bo|br|cl|co|cr|cu|ec|sv|gt|ht|hn|mx|ni|pa|py|pe|pr|do|uy|ve)_/.test(f) && !f.startsWith("x_")) unlinkSync(join(outDir, f));

/** Partículas que brillan en la oscuridad. */
const LUMINOUS = new Set(["brasa", "chispa", "estrella", "luciernaga", "pixel"]);

/** Las dos alas juntas como se ven desde atrás, con un hueco para la espalda. */
function pair(frame, gap = 8) {
  const cv = new Canvas(W * 2 + gap, H);
  for (let y = 0; y < H; y++)
    for (let x = 0; x < W; x++) {
      const c = frame.get(x, y);
      if (!c[3]) continue;
      cv.set(W + gap + x, y, c);
      cv.set(W - 1 - x, y, c);
    }
  return cv;
}

const empty = (cv) => !cv.data.some((v, i) => i % 4 === 3 && v);
const missing = CAPES.filter((c) => !CONJUNTOS[c.id]).map((c) => c.id);
if (missing.length) throw new Error(`capas sin alas: ${missing.join(", ")}`);

const catalog = [];
const sheets = [];
for (const cape of CAPES) {
  const palette = capePalette(capesDir, cape);
  const spec = CONJUNTOS[cape.id];
  const d = { ...(typeof spec === "function" ? spec(palette) : spec), palette, seed: catalog.length };
  const frames = render(d);
  // ¿cuántas capas usa? (la de partículas solo si tiene algo)
  const layers = frames.some((f) => !empty(f[3])) ? 4 : 3;
  const sw = W * layers, sh = H * frames.length;
  const strip = new Canvas(sw, sh);
  frames.forEach((f, fi) =>
    f.slice(0, layers).forEach((cv, li) => {
      for (let y = 0; y < H; y++)
        for (let x = 0; x < W; x++) {
          const c = cv.get(x, y);
          if (c[3]) strip.set(li * W + x, fi * H + y, c);
        }
    }),
  );
  writeFileSync(join(outDir, `${cape.id}.png`), encodePng(sw, sh, strip.data));
  const p = pair(flatten(frames[0]));
  writeFileSync(join(outDir, `${cape.id}.preview.png`), encodePng(p.w, p.h, p.data));

  let glowMask = d.glowLayers ?? 0;
  if (d.family === "llamas" || d.glowAll) glowMask = 0b1111;
  if (layers === 4 && LUMINOUS.has(d.part?.type)) glowMask |= 0b1000;
  glowMask &= (1 << layers) - 1;
  catalog.push({
    id: cape.id,
    name: cape.name,
    collection: cape.collection,
    ...(cape.series ? { series: cape.series } : {}),
    set: cape.id,
    w: W,
    h: H,
    layers,
    rootX: ROOT[0],
    rootY: ROOT[1],
    joint: JOINT,
    frames: frames.length,
    frameMs: d.frameMs ?? (d.family === "glitch" ? 90 : 120),
    flap: d.flap ?? FLAP[d.family] ?? "bird",
    glowMask,
    detail: d.det ?? 2,
    size: d.size ?? 1,
  });
  sheets.push({ id: cape.id, frames });
}

writeFileSync(
  join(root, "src", "wings.js"),
  "// Generado por scripts/generar-alas.mjs — no editar a mano.\n" +
    `export const WINGS = ${JSON.stringify(catalog, null, 1)};\n`,
);
console.log(`${catalog.length} alas →`, outDir);

// Hoja de revisión: cada ala (par completo, capas unidas) en 4 fotogramas, ampliada; 2 alas por fila.
const sheetPath = process.argv[2];
if (sheetPath) {
  const S = 2, cols = 4, per = 2, cellW = (W * 2 + 8) * S + 8, cellH = H * S + 8;
  const rows = Math.ceil(sheets.length / per);
  const sheet = new Canvas(cellW * cols * per + 16, cellH * rows);
  for (let y = 0; y < sheet.h; y++)
    for (let x = 0; x < sheet.w; x++) sheet.set(x, y, ((x >> 3) + (y >> 3)) % 2 ? [58, 62, 70, 255] : [48, 52, 60, 255]);
  sheets.forEach(({ frames }, i) => {
    const r = Math.floor(i / per), ox = (i % per) * (cellW * cols + 16);
    for (let c = 0; c < cols; c++) {
      const f = frames[Math.floor((c * frames.length) / cols)];
      pair(flatten(f)).blit(sheet, ox + c * cellW + 4, r * cellH + 4, S);
    }
  });
  writeFileSync(sheetPath, encodePng(sheet.w, sheet.h, sheet.data));
  console.log("hoja:", sheetPath);
}
