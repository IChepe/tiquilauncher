// International Update: catálogo por país. node --test test/mundo.test.mjs
import test from "node:test";
import assert from "node:assert/strict";
import { existsSync } from "node:fs";
import { fileURLToPath } from "node:url";
import worker, { petInfo } from "../src/index.js";
import { MUNDO, delMundo } from "../src/mundo.js";
import { CAPES } from "../src/capes.js";
import { WINGS } from "../src/wings.js";
import { HATS } from "../src/hats.js";

const pide = (ruta) => worker.fetch(new Request("https://x" + ruta), {}, {});
const archivo = (r) => existsSync(fileURLToPath(new URL("../public/v1/" + r, import.meta.url)));

test("hay 21 países con al menos 8 piezas de cada tipo", () => {
  assert.equal(Object.keys(MUNDO).length, 21);
  for (const c of Object.values(MUNDO)) for (const t of ["capes", "wings", "hats", "pets"]) assert.ok(c[t].length >= 8, `${c.id} ${t}`);
});

test("cada pieza tiene sus archivos y no repite id", () => {
  const vistos = new Set();
  for (const c of Object.values(MUNDO)) for (const [t, fin] of [["capes", [".png", ".hd.png", ".anim.png"]], ["wings", [".png"]], ["hats", [".json", ".png", ".mini.png"]], ["pets", [".json", ".png", ".mini.png"]]])
    for (const x of c[t]) {
      assert.match(x.id, /^[a-z0-9_]{1,32}$/);
      assert.ok(!vistos.has(t + x.id), "repetida " + x.id);
      vistos.add(t + x.id);
      for (const f of fin) assert.ok(archivo(`${t}/${x.id}${f}`), `falta ${t}/${x.id}${f}`);
    }
});

test("GET /v1/world/<país> entrega solo ese país", async () => {
  const r = await pide("/v1/world/mx");
  assert.equal(r.status, 200);
  const d = await r.json();
  assert.equal(d.name, "México");
  assert.ok(d.capes.some((c) => c.id === "mx_quetzalcoatl" && c.frames === 24));
  for (const mal of ["zz", "to"]) assert.equal((await pide("/v1/world/" + mal)).status, 404);
});

test("las piezas de los países se pueden poner, pero no salen en los catálogos generales", () => {
  assert.ok(delMundo("cape", "mx_quetzalcoatl") && delMundo("hat", "bo_s_bombin") && delMundo("wings", "cl_caleuche"));
  assert.equal(petInfo("mx_p_ajolote:natural:-:d:normal")?.id, "mx_p_ajolote");
  assert.equal(petInfo("mx_p_nada:natural:-:d:normal"), null);
  for (const l of [CAPES, WINGS, HATS]) assert.ok(!l.some((x) => Object.values(MUNDO).some((c) => [...c.capes, ...c.hats].some((y) => y.id === x.id))));
});
