// Genera los sombreros: node scripts/generar-sombreros.mjs [--hoja archivo.png]
//   public/v1/hats/<id>.json  modelo (cajas ya convertidas en caras, ver sombreros/motor.mjs)
//   public/v1/hats/<id>.png   textura (fotogramas uno debajo de otro)
//   public/v1/hats/<id>.mini.png  miniatura para el launcher
//   src/hats.js               catálogo
import { mkdirSync, readdirSync, rmSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { encodePng } from "./png.mjs";
import { Hat, art, flat, hash, render } from "./sombreros/motor.mjs";
import { HATS } from "./sombreros/navidad.mjs";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const out = join(root, "public", "v1", "hats");
mkdirSync(out, { recursive: true });
// Los exclusivos (x_…) no se tocan: los hace generar-exclusivos.mjs.
for (const f of readdirSync(out)) if (/^(?!x_)[a-z0-9_]+(\.mini)?\.(json|png)$/.test(f) && !/^(?:ar|bo|br|cl|co|cr|cu|ec|sv|gt|ht|hn|mx|ni|pa|py|pe|pr|do|uy|ve)_/.test(f)) rmSync(join(out, f));

// Maniquí de las miniaturas (dibujo propio, no es una skin de Mojang).
const doll = new Hat("maniqui");
const skin = "#c99b7a", hair = "#4a3428";
const face = art(["hhhhhhhh", "hhhhhhhh", "hssssssh", "ssssssss", "swbssbws", "ssssssss", "ssmmmmss", "ssssssss"], { h: hair, s: skin, w: "#ffffff", b: "#3a5f9e", m: "#8f5f4a" }, skin);
const side = art(["hhhhhhhh", "hhhhhhhh", "hhhhhhhs", "hhhhhsss", "hhhhssss", "hhhsssss", "ssssssss", "ssssssss"], { h: hair, s: skin }, skin);
const sideL = art(["hhhhhhhh", "hhhhhhhh", "shhhhhhh", "ssshhhhh", "sssshhhh", "ssssshhh", "ssssssss", "ssssssss"], { h: hair, s: skin }, skin);
doll.box(0, 0, 0, 8, 8, 8, { front: face, left: side, right: sideL, back: flat(hair), top: flat(hair), bottom: flat(skin) });
doll.box(0, -8, 0, 8, 8, 4, flat("#2f7a55")).both((s) => doll.box(6 * s, -8, 0, 4, 8, 4, flat("#2a6d4c")));
const body = doll.bake();

const ids = new Set(), catalog = [], sheet = [];
for (const { id, name, nameEn, collection, frames, frameMs, model } of HATS) {
  if (!/^[a-z0-9_]{1,32}$/.test(id) || ids.has(id)) throw new Error("id inválido o repetido: " + id);
  ids.add(id);
  const { w, h, parts, data } = model;
  const json = Buffer.from(JSON.stringify({ id, w, h, frames, frameMs, parts }));
  const png = encodePng(w, h * frames, data);
  writeFileSync(join(out, id + ".json"), json);
  writeFileSync(join(out, id + ".png"), png);
  // Encuadre: que quepa el sombrero completo con la cara.
  const ys = parts.flatMap((q) => q.q.filter((_, i) => i % 5 === 1)), xs = parts.flatMap((q) => q.q.filter((_, i) => i % 5 === 0).map(Math.abs));
  const top = Math.max(12, Math.max(...ys) / 100), low = -1.5, wide = Math.max(9, Math.max(...xs) / 100);
  const mini = render([body, model], { size: 160, zoom: Math.min(8.2, 138 / (top - low + 3), 72 / wide), cy: (top + low) / 2 + 0.6, frame: 1 });
  writeFileSync(join(out, id + ".mini.png"), encodePng(160, 160, mini));
  catalog.push({ id, name, nameEn, collection, update: "navidad", rev: hash(json, png) });
  sheet.push(mini);
  console.log(id.padEnd(18), `${model.quads} caras, textura ${w}×${h}×${frames}, ${(json.length / 1024).toFixed(0)} KB + ${(png.length / 1024).toFixed(1)} KB`);
}
writeFileSync(join(root, "src", "hats.js"), "// Generado por scripts/generar-sombreros.mjs — no editar a mano.\nexport const HATS = " + JSON.stringify(catalog, null, 1) + ";\n");
console.log(HATS.length, "sombreros en", new Set(HATS.map((h) => h.collection)).size, "colecciones");

const at = process.argv.indexOf("--hoja");
if (at > 0) {
  const cols = 10, S = 160, rows = Math.ceil(sheet.length / cols), W = cols * S, buf = Buffer.alloc(W * rows * S * 4);
  sheet.forEach((m, i) => {
    for (let y = 0; y < S; y++)
      for (let x = 0; x < S; x++) {
        const s = (y * S + x) * 4, d = ((Math.floor(i / cols) * S + y) * W + (i % cols) * S + x) * 4, a = m[s + 3] / 255;
        const bg = (Math.floor(i / cols) + i) % 2 ? [48, 60, 84] : [58, 72, 98];
        for (let k = 0; k < 3; k++) buf[d + k] = m[s + k] * a + bg[k] * (1 - a);
        buf[d + 3] = 255;
      }
  });
  writeFileSync(process.argv[at + 1], encodePng(W, rows * S, buf));
}
