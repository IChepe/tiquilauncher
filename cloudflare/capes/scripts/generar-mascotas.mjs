// Genera las mascotas: node scripts/generar-mascotas.mjs [--hoja archivo.png]
//   public/v1/pets/<id>.json      modelo: huesos, animación y caras (ver mascotas/motor.mjs)
//   public/v1/pets/<id>.png       textura; una copia por color, una debajo de otra
//   public/v1/pets/<id>.mini.png  miniatura
//   public/v1/pets/acc/<id>.*     accesorios
//   src/pets.js                   catálogo
import { mkdirSync, readdirSync, rmSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { encodePng } from "./png.mjs";
import { hash } from "./sombreros/motor.mjs";
import { COLORES, ESCALA, apply, dibujar, pose } from "./mascotas/motor.mjs";
import { ACCESORIOS } from "./mascotas/accesorios.mjs";
import { MOBS } from "./mascotas/mobs.mjs";
import { MUNDO } from "./mascotas/mundo.mjs";
import { CR } from "./mascotas/costarica.mjs";

const root = join(dirname(fileURLToPath(import.meta.url)), ".."), out = join(root, "public", "v1", "pets");
mkdirSync(join(out, "acc"), { recursive: true });
for (const d of [out, join(out, "acc")]) for (const f of readdirSync(d)) if (/^(?!x_)[a-z0-9_]+(\.mini)?\.(json|png)$/.test(f) && !/^(?:ar|bo|br|cl|co|cr|cu|ec|sv|gt|ht|hn|mx|ni|pa|py|pe|pr|do|uy|ve)_/.test(f)) rmSync(join(d, f));

const ids = new Set(), pets = [], accs = [], hoja = [];
const revisa = (id) => { if (!/^[a-z0-9_]{1,32}$/.test(id) || ids.has(id)) throw new Error("id inválido o repetido: " + id); ids.add(id); };
for (const { id, name, nameEn, collection, make } of [...MOBS, ...MUNDO, ...CR]) {
  revisa(id);
  const m = make().hornear();
  // Tamaño en el hombro: que quepa al lado de la cabeza sin meterse en ella.
  const s = +Math.min(ESCALA, 11.5 / m.alto, 5 / m.medio).toFixed(3), x = +Math.min(8.6, Math.max(6.6, 4.6 + Math.min(m.medio, 5.4) * s)).toFixed(2);
  const json = Buffer.from(JSON.stringify({ id, w: m.w, h: m.h, colores: COLORES.length, s, x, alto: m.alto, anclas: m.anclas, huesos: m.huesos, parts: m.parts })), png = encodePng(m.w, m.h * COLORES.length, m.data);
  writeFileSync(join(out, id + ".json"), json);
  writeFileSync(join(out, id + ".png"), png);
  const mini = dibujar([{ m, ms: 1500 }], { w: 160, yaw: 30, pitch: 13, zoom: Math.min(9.4, 142 / m.alto, 68 / m.medio), c: [0, m.alto / 2 - 0.2, 0] });
  writeFileSync(join(out, id + ".mini.png"), encodePng(160, 160, mini));
  pets.push({ id, name, nameEn, collection, update: "pets", rev: hash(json, png) });
  hoja.push(mini);
}
for (const { id, name, nameEn, lugar, make } of ACCESORIOS) {
  revisa("acc_" + id);
  const m = make().hornear([COLORES[0]]);
  const json = Buffer.from(JSON.stringify({ id, w: m.w, h: m.h, lugar, huesos: m.huesos, parts: m.parts })), png = encodePng(m.w, m.h, m.data);
  writeFileSync(join(out, "acc", id + ".json"), json);
  writeFileSync(join(out, "acc", id + ".png"), png);
  // Encuadre: centrado en lo que ocupa.
  const B = pose(m.huesos, 1500), ps = m.parts.flatMap((p) => Array.from({ length: p.q.length / 5 }, (_, i) => apply(B[p.b], [0, 1, 2].map((k) => p.q[i * 5 + k] / 100))));
  const lo = [0, 1, 2].map((k) => Math.min(...ps.map((p) => p[k]))), hi = [0, 1, 2].map((k) => Math.max(...ps.map((p) => p[k])));
  const mini = dibujar([{ m, ms: 1500 }], { w: 96, yaw: 28, pitch: 18, zoom: Math.min(13, 78 / Math.hypot(hi[0] - lo[0], hi[2] - lo[2], (hi[1] - lo[1]) * 0.6), 70 / (hi[1] - lo[1])), c: lo.map((v, k) => (v + hi[k]) / 2) });
  writeFileSync(join(out, "acc", id + ".mini.png"), encodePng(96, 96, mini));
  accs.push({ id, name, nameEn, lugar, rev: hash(json, png) });
}
const colores = COLORES.map(({ id, name, nameEn, muestra }) => ({ id, name, nameEn, muestra }));
writeFileSync(join(root, "src", "pets.js"), `// Generado por scripts/generar-mascotas.mjs — no editar a mano.\nexport const PET_COLORS = ${JSON.stringify(colores, null, 1)};\nexport const PET_ACCESSORIES = ${JSON.stringify(accs, null, 1)};\nexport const PETS = ${JSON.stringify(pets, null, 1)};\n`);
console.log(pets.length, "mascotas en", new Set(pets.map((p) => p.collection)).size, "colecciones;", accs.length, "accesorios");
const at = process.argv.indexOf("--hoja");
if (at > 0) {
  const cols = 15, S = 160, filas = Math.ceil(hoja.length / cols), W = cols * S, b = Buffer.alloc(W * filas * S * 4);
  hoja.forEach((m, i) => { for (let y = 0; y < S; y++) for (let x = 0; x < S; x++) { const s = (y * S + x) * 4, d = ((Math.floor(i / cols) * S + y) * W + (i % cols) * S + x) * 4, a = m[s + 3] / 255, bg = (Math.floor(i / cols) + i) % 2 ? [48, 60, 84] : [58, 72, 98]; for (let k = 0; k < 3; k++) b[d + k] = m[s + k] * a + bg[k] * (1 - a); b[d + 3] = 255; } });
  writeFileSync(process.argv[at + 1], encodePng(W, filas * S, b));
}
