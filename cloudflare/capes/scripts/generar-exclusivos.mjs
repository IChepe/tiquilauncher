// Genera los sombreros exclusivos del staff: node scripts/generar-exclusivos.mjs
//   public/v1/hats/x_….json|.png|.mini.png y src/exclusivos.js (no salen en el catálogo público)
import { writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { encodePng } from "./png.mjs";
import { Hat, flat, hash, render } from "./sombreros/motor.mjs";
import { STAFF } from "./sombreros/staff.mjs";

const root = join(dirname(fileURLToPath(import.meta.url)), ".."), out = join(root, "public", "v1", "hats");
const doll = new Hat("maniqui");
doll.box(0, 0, 0, 8, 8, 8, flat("#c99b7a")).box(0, -8, 0, 8, 8, 4, flat("#2f7a55"));
const body = doll.bake();

const lista = STAFF.map(({ id, name, nameEn, collection, frames, frameMs, model }) => {
  const { w, h, parts, data } = model;
  const json = Buffer.from(JSON.stringify({ id, w, h, frames, frameMs, parts })), png = encodePng(w, h * frames, data);
  writeFileSync(join(out, id + ".json"), json);
  writeFileSync(join(out, id + ".png"), png);
  writeFileSync(join(out, id + ".mini.png"), encodePng(160, 160, render([body, model], { size: 160, zoom: 7.6, cy: 6.6, frame: 2 })));
  return { id, name, nameEn, collection, rev: hash(json, png) };
});
writeFileSync(join(root, "src", "exclusivos.js"), "// Generado por scripts/generar-exclusivos.mjs — no editar a mano.\nexport const STAFF_HATS = " + JSON.stringify(lista, null, 1) + ";\n");
console.log(lista.map((x) => x.id + " " + x.rev).join("\n"));
