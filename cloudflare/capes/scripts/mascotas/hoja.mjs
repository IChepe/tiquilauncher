// Hoja de revisión: node hoja.mjs archivo.png [mobs|mundo|costarica] [desde] [hasta] [yaw] [ms]
import { writeFileSync } from "node:fs";
import { encodePng } from "../png.mjs";
import { dibujar } from "./motor.mjs";
const [out, que = "mobs", a = 0, b = 99, yaw = 28, ms = 1500, st = "{}"] = process.argv.slice(2);
const mod = await import(`./${que}.mjs`), L = (mod.MOBS ?? mod.MUNDO ?? mod.CR).slice(+a, +b);
const S = 230, cols = 9, rows = Math.ceil(L.length / cols), W = cols * S, buf = Buffer.alloc(W * rows * S * 4);
L.forEach((x, i) => {
  let m;
  try { m = x.make().hornear(); } catch (e) { console.log("ERROR", x.id, e.message); return; }
  console.log(String(+a + i).padStart(2), x.id.padEnd(22), m.quads, `${m.w}x${m.h}`, "medio", m.medio, "alto", m.alto);
  const im = dibujar([{ m, ms: +ms, st: JSON.parse(st) }], { w: S, yaw: +yaw, zoom: Math.min(12.5, 200 / Math.max(m.alto, m.medio * 2.3)), c: [0, m.alto / 2 - 0.3, 0], fondo: (i + Math.floor(i / cols)) % 2 ? [74, 92, 132] : [88, 106, 146] });
  for (let r = 0; r < S; r++) im.copy(buf, ((Math.floor(i / cols) * S + r) * W + (i % cols) * S) * 4, r * S * 4, (r + 1) * S * 4);
});
writeFileSync(out, encodePng(W, rows * S, buf)); console.log(L.length);
