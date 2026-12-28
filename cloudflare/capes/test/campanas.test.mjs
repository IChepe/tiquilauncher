// node --test test/     Campañas de partners de punta a punta, con D1 en memoria y Twitch y Mojang de mentira.
import { test, beforeEach, after } from "node:test";
import assert from "node:assert/strict";
import { DatabaseSync } from "node:sqlite";
import { readFileSync } from "node:fs";
import { generateKeyPairSync, createSign } from "node:crypto";
import { PARTNERS, claves } from "../src/partners.js";
import { MOJANG_KEYS } from "../src/mojang-keys.js";
import { olvidarToken } from "../src/twitch.js";
import * as K from "../src/campanas.js";

for (const p of PARTNERS) if (p.oculto) assert.ok(claves(p).every((c) => /^\w+:x_/.test(c)), "los ids de un partner oculto empiezan con x_");
PARTNERS.length = 0;
const mojang = generateKeyPairSync("rsa", { modulusLength: 2048 });
MOJANG_KEYS.push(mojang.publicKey.export({ type: "spki", format: "der" }).toString("base64"));
const { default: worker } = await import("../src/index.js");

const DEMO = { id: "demo", name: "Demo", twitch: "Canal_Demo", color: "#ff0000", visible: true, hats: [{ id: "x_gorro", rev: "r1" }], pets: [{ id: "x_mascota", rev: "r2" }] };
const OTRO = { id: "otro", name: "Otro", twitch: "canal_otro", color: "#00ff00", visible: true, hats: [{ id: "x_otro", rev: "r3" }] };
const OCULTO = { id: "oculto", name: "Oculto", twitch: "canal_oculto", visible: false, hats: [{ id: "x_secreto", rev: "r4" }] };
PARTNERS.push(DEMO, OTRO, OCULTO);
after(() => { globalThis.fetch = fetchReal; });

/** D1 sobre SQLite: solo lo que usa el servidor. */
function d1(db) {
  const st = (sql, args = []) => ({
    bind: (...a) => st(sql, a),
    first: async () => db.prepare(sql).get(...args) ?? null,
    all: async () => ({ results: db.prepare(sql).all(...args) }),
    run: async () => ({ meta: { changes: Number(db.prepare(sql).run(...args).changes) } }),
    lote: () => (/^\s*SELECT/i.test(sql) ? { results: db.prepare(sql).all(...args) } : { meta: { changes: Number(db.prepare(sql).run(...args).changes) } }),
  });
  return { prepare: (sql) => st(sql), batch: async (l) => l.map((s) => s.lote()) };
}

let env, vivos, twitch, llamadas;
const fetchReal = globalThis.fetch, responde = (o, status = 200) => new Response(JSON.stringify(o), { status });
globalThis.fetch = async (url) => {
  const u = new URL(url);
  llamadas.push(u.hostname);
  if (twitch === "caido") return responde({}, 503);
  if (u.hostname === "id.twitch.tv") return responde({ access_token: "t" + llamadas.length, expires_in: 5000 });
  if (twitch === "token_viejo") { twitch = "bien"; return responde({}, 401); }
  return responde({ data: u.searchParams.getAll("user_login").filter((c) => vivos[c]).map((c) => ({ user_login: c, id: vivos[c], type: "live" })) });
};
beforeEach(() => {
  const db = new DatabaseSync(":memory:");
  db.exec(readFileSync(new URL("../schema.sql", import.meta.url), "utf8"));
  env = { DB: d1(db), TWITCH_ID: "a", TWITCH_SECRET: "b", CAMPAIGN_KEY: "clave-de-prueba", db };
  db.prepare("INSERT INTO partner_owners VALUES (?, ?), (?, ?), (?, ?)").run("111111", "demo", "222222", "otro", "333333", "oculto");
  vivos = {}; twitch = "bien"; llamadas = []; olvidarToken();
});

const H = 3600, T0 = Date.UTC(2026, 11, 10, 20) / 1000, MIN = 60;
const pide = (m, p, b, h = {}) => worker.fetch(new Request("https://x" + p, { method: m, body: b && JSON.stringify(b), headers: h }), env);
const bot = async (discord, accion, clave = "Bearer clave-de-prueba") => { const r = await pide("POST", "/v1/partners/bot", { discord, accion }, { Authorization: clave }); return { status: r.status, ...(await r.json()) }; };

/** Petición firmada igual que la firma el launcher. */
function firmada(uuid, campo, valor, prefijo, firmante = generateKeyPairSync("rsa", { modulusLength: 2048 })) {
  const spki = firmante.publicKey.export({ type: "spki", format: "der" }), vence = Math.floor(Date.now() / 1000) * 1000 + H * 1000, cab = Buffer.alloc(24);
  Buffer.from(uuid, "hex").copy(cab); cab.writeBigInt64BE(BigInt(vence), 16);
  const ts = Math.floor(Date.now() / 1000);
  return { uuid, ts, [campo]: valor, publicKey: spki.toString("base64"), expiresAt: new Date(vence).toISOString(), keySignature: createSign("RSA-SHA1").update(Buffer.concat([cab, spki])).sign(mojang.privateKey).toString("base64"), signature: createSign("RSA-SHA256").update(`${prefijo}:${uuid}:${ts}:${valor ?? ""}`).sign(firmante.privateKey).toString("base64") };
}
const ANA = "a".repeat(32), BETO = "b".repeat(32);
const put = async (p, b) => { const r = await pide("PUT", p, b); return { status: r.status, ...(await r.json()) }; };
const reclama = (u, p = "demo") => put("/v1/me/claim", firmada(u, "claim", p, "tiquiclaim"));
const gorro = (u, id) => put("/v1/me/hat", firmada(u, "hat", id, "tiquihat"));

test("sin directo no se activa ni se gasta", async () => {
  assert.deepEqual(await K.activar(env, DEMO, T0), { estado: "sin_directo", quedan: 3 });
});

test("tres directos al mes; el cuarto no, y el mes siguiente se renuevan", async () => {
  for (const [i, q] of [[1, 2], [2, 1], [3, 0]]) {
    vivos.canal_demo = "d" + i;
    const t = T0 + i * 24 * H;
    assert.deepEqual(await K.activar(env, DEMO, t), { estado: "activada", quedan: q });
    assert.equal((await K.desactivar(env, DEMO, t + H)).estado, "desactivada");
  }
  vivos.canal_demo = "d4";
  const r = await K.activar(env, DEMO, T0 + 5 * 24 * H);
  assert.equal(r.estado, "sin_activaciones");
  assert.equal(r.renueva, Date.UTC(2027, 0, 1, 6) / 1000);
  assert.equal((await K.activar(env, DEMO, r.renueva - 1)).estado, "sin_activaciones");
  assert.deepEqual(await K.activar(env, DEMO, r.renueva), { estado: "activada", quedan: 2 });
});

test("el mes se cuenta con la hora de Costa Rica", () => {
  assert.equal(K.mes(Date.UTC(2027, 0, 1, 5, 59) / 1000), "2026-12");
  assert.equal(K.mes(Date.UTC(2027, 0, 1, 6) / 1000), "2027-01");
});

test("activar dos veces, incluso a la vez, gasta una sola", async () => {
  vivos.canal_demo = "d1";
  const r = await Promise.all([K.activar(env, DEMO, T0), K.activar(env, DEMO, T0), K.activar(env, DEMO, T0)]);
  assert.deepEqual(r.map((x) => x.estado).sort(), ["activada", "ya_activa", "ya_activa"]);
  assert.equal((await K.resumen(env, DEMO, T0)).quedan, 2);
});

test("cerrarla sin querer y volver a abrir en el mismo directo no gasta otra", async () => {
  vivos.canal_demo = "d1";
  await K.activar(env, DEMO, T0);
  await K.desactivar(env, DEMO, T0 + H);
  assert.deepEqual(await K.activar(env, DEMO, T0 + H + 60), { estado: "reabierta", quedan: 2 });
});

test("se cierra sola al terminar el directo, con 10 minutos para volver", async () => {
  vivos.canal_demo = "d1";
  await K.activar(env, DEMO, T0);
  await K.revisar(env, T0 + H);
  vivos = {}; // se le fue el internet
  assert.equal((await K.revisar(env, T0 + H + 9 * MIN)).abiertas, 1);
  vivos.canal_demo = "d2"; // vuelve con otro directo
  await K.revisar(env, T0 + H + 9.5 * MIN);
  assert.equal((await K.resumen(env, DEMO, T0 + 2 * H)).quedan, 2);
  vivos = {};
  assert.equal((await K.revisar(env, T0 + H + 19 * MIN)).abiertas, 1);
  assert.equal((await K.revisar(env, T0 + H + 20 * MIN)).cerradas, 1);
  assert.equal(await K.reclamable(env, "demo", T0 + H + 20 * MIN), false);
});

test("si Twitch se cae no se cierra ni se gasta nada, pero hay un tope de 12 horas", async () => {
  twitch = "caido";
  assert.deepEqual(await K.activar(env, DEMO, T0), { estado: "twitch", quedan: 3 });
  twitch = "bien"; vivos.canal_demo = "d1";
  await K.activar(env, DEMO, T0);
  twitch = "caido";
  assert.equal((await K.revisar(env, T0 + 5 * H)).abiertas, 1);
  assert.equal(await K.reclamable(env, "demo", T0 + 12 * H), false);
  assert.equal((await K.revisar(env, T0 + 12 * H)).cerradas, 1);
  twitch = "bien";
  assert.equal((await K.activar(env, DEMO, T0 + 12 * H + 60)).estado, "activada", "un directo eterno gasta otra activación");
});

test("renueva el permiso de Twitch si lo anularon", async () => {
  twitch = "token_viejo"; vivos.canal_demo = "d1";
  assert.equal((await K.activar(env, DEMO, T0)).estado, "activada");
});

test("sin campañas abiertas no se llama a Twitch", async () => {
  await K.revisar(env, T0);
  assert.deepEqual(llamadas, []);
});

test("un partner no afecta a otro", async () => {
  vivos.canal_demo = "d1"; vivos.canal_otro = "o1";
  await K.activar(env, DEMO, T0); await K.activar(env, OTRO, T0);
  delete vivos.canal_demo;
  await K.revisar(env, T0 + H); 
  assert.equal(await K.reclamable(env, "demo", T0 + H), false);
  assert.equal(await K.reclamable(env, "otro", T0 + H), true);
});

test("bot: exige la clave y solo atiende a partners", async () => {
  assert.equal((await bot("111111", "activar", "Bearer otra")).status, 401);
  assert.equal((await bot("111111", "activar", "")).status, 401);
  const c = env.CAMPAIGN_KEY; delete env.CAMPAIGN_KEY;
  assert.equal((await bot("111111", "activar", "Bearer undefined")).status, 401);
  env.CAMPAIGN_KEY = c;
  assert.equal((await bot("999999", "activar")).estado, "no_partner");
  assert.equal((await bot("333333", "activar")).estado, "no_partner", "un partner oculto no puede activar");
  assert.equal((await bot("111111", "constructor")).status, 400);
  assert.equal((await bot("111111", "activar")).estado, "sin_directo");
  vivos.canal_demo = "d1";
  assert.equal((await bot("111111", "activar")).estado, "activada");
  const e = await bot("111111", "estado");
  assert.equal(e.estado, "activa"); assert.equal(e.personas, 0);
});

test("de punta a punta: reclamar solo en vivo, ponérselo y conservarlo", async () => {
  assert.equal((await gorro(ANA, "x_gorro")).status, 403);
  assert.equal((await reclama(ANA)).status, 409, "no está en vivo");
  vivos.canal_demo = "d1"; await bot("111111", "activar");
  assert.equal((await (await pide("GET", "/v1/partners")).json()).find((p) => p.id === "demo").live, true);
  const r = await reclama(ANA);
  assert.equal(r.status, 200); assert.deepEqual(r.items.sort(), ["hat:x_gorro", "pet:x_mascota"]);
  assert.equal((await reclama(ANA)).status, 200, "repetir no falla");
  assert.equal((await bot("111111", "estado")).personas, 1);
  assert.equal((await gorro(ANA, "x_gorro")).status, 200);
  assert.equal((await gorro(BETO, "x_gorro")).status, 403, "Beto no lo reclamó");
  assert.equal((await gorro(ANA, "x_otro")).status, 403, "es de otro partner");
  const m = "x_mascota:natural:-:d:normal";
  assert.equal((await put("/v1/me/pet", firmada(ANA, "pet", m, "tiquipet"))).status, 200);
  assert.equal((await put("/v1/me/pet", firmada(BETO, "pet", m, "tiquipet"))).status, 403);
  await bot("111111", "desactivar");
  assert.equal((await reclama(BETO)).status, 409, "ya terminó");
  const j = await (await pide("GET", "/v1/players/" + ANA)).json();
  assert.deepEqual(j.hat, { id: "x_gorro", rev: "r1" }); assert.equal(j.pet.id, "x_mascota");
  assert.deepEqual((await (await pide("GET", `/v1/players/${ANA}/claims`)).json()).sort(), ["hat:x_gorro", "pet:x_mascota"]);
  assert.equal((await gorro(ANA, null)).status, 200); assert.equal((await gorro(ANA, "x_gorro")).status, 200, "se lo vuelve a poner");
});

test("no se reclama con la firma de otra persona ni con otra petición", async () => {
  vivos.canal_demo = "d1"; await bot("111111", "activar");
  assert.equal((await put("/v1/me/claim", { ...firmada(ANA, "claim", "demo", "tiquiclaim"), uuid: BETO })).status, 401);
  assert.equal((await put("/v1/me/claim", firmada(ANA, "claim", "demo", "tiquihat"))).status, 401);
  assert.equal((await reclama(ANA, "oculto")).status, 400);
  assert.equal((await put("/v1/me/claim", firmada(ANA, "claim", null, "tiquiclaim"))).status, 400);
});

test("los exclusivos no salen en los catálogos y los ocultos en ninguna parte", async () => {
  for (const c of ["capes", "wings", "hats", "pets"]) assert.doesNotMatch(await (await pide("GET", "/v1/" + c)).text(), /x_/);
  const p = await (await pide("GET", "/v1/partners")).text();
  assert.match(p, /x_gorro/); assert.doesNotMatch(p, /oculto|x_secreto|111111/);
});

test("un ensayo funciona completo, pero no se ve en el launcher", async () => {
  PARTNERS.push({ id: "prueba", name: "Ensayo", twitch: "canal_ensayo", visible: true, ensayo: true, hats: [{ id: "x_ensayo", rev: "1" }] });
  try {
    env.db.prepare("INSERT INTO partner_owners VALUES ('444444', 'prueba')").run();
    vivos.canal_ensayo = "e1";
    const r = await bot("444444", "activar");
    assert.equal(r.estado, "activada"); assert.equal(r.ensayo, true);
    assert.equal((await reclama(ANA, "prueba")).status, 200);
    assert.doesNotMatch(await (await pide("GET", "/v1/partners")).text(), /nsayo/);
    assert.equal((await bot("111111", "estado")).ensayo, false);
  } finally {
    PARTNERS.pop();
  }
});

test("lo de siempre sigue igual", async () => {
  const { HATS } = await import("../src/hats.js");
  assert.equal((await gorro(BETO, HATS[0].id)).status, 200);
  assert.equal((await gorro(BETO, "no_existe")).status, 400);
  assert.equal((await (await pide("GET", "/v1/players/" + BETO)).json()).hat.id, HATS[0].id);
});

const NUEVO = { id: "nuevo", name: "Nuevo", twitch: "canal_nuevo", color: "#4fd2f5", visible: true, oculto: true, desde: T0, hats: [{ id: "x_nuevo_gorro", name: "Gorro secreto", rev: "r9" }], wings: [{ id: "x_nuevo_alas", name: "Alas secretas" }] };
const conNuevo = async (fn) => { PARTNERS.push(NUEVO); env.ASSETS = { fetch: async () => new Response("archivo") }; try { await fn(); } finally { PARTNERS.pop(); } };
const estado = async (p) => (await pide("GET", p)).status;

test("un partner oculto solo muestra siluetas hasta su primera activación, y después se queda a la vista", () => conNuevo(async () => {
  let t = await (await pide("GET", "/v1/partners")).text(), p = JSON.parse(t).find((x) => x.id === "nuevo");
  assert.doesNotMatch(t, /x_nuevo|secret/);
  assert.deepEqual([p.soon, p.live, p.silhouettes], [true, false, [{ kind: "hat" }, { kind: "wings" }]]);
  for (const f of ["hats/x_nuevo_gorro.json", "hats/x_nuevo_gorro.png", "hats/x_nuevo_gorro.mini.png", "wings/x_nuevo_alas.png"]) assert.equal(await estado("/v1/" + f), 404, f);
  assert.equal(await estado("/v1/hats/x_casco_staff.json"), 200);
  vivos.canal_nuevo = "77";
  assert.equal((await K.activar(env, NUEVO, T0 - 1)).estado, "aun_no");
  assert.equal(await estado("/v1/hats/x_nuevo_gorro.json"), 404);
  assert.deepEqual(await K.activar(env, NUEVO, T0), { estado: "activada", quedan: 2 });
  for (const f of ["hats/x_nuevo_gorro.json", "wings/x_nuevo_alas.png"]) assert.equal(await estado("/v1/" + f), 200, f);
  await K.desactivar(env, NUEVO, T0 + 60);
  p = (await (await pide("GET", "/v1/partners")).json()).find((x) => x.id === "nuevo");
  assert.deepEqual([p.soon, p.live, p.hats[0].name], [undefined, false, "Gorro secreto"]);
}));

/** Mojang de mentira: { nick: uuid }; "bloquea" hace que las dos direcciones de Mojang respondan 403. */
function conMojang(nicks, { bloquea = false, espejo = true } = {}) {
  const antes = globalThis.fetch;
  globalThis.fetch = async (u) => {
    const { hostname, pathname } = new URL(u), n = pathname.split("/").pop(), e = Object.entries(nicks).find(([k]) => k.toLowerCase() === n.toLowerCase());
    if (hostname === "playerdb.co") return !espejo ? responde({}, 500) : e ? responde({ code: "player.found", data: { player: { raw_id: e[1], username: e[0] } } }) : responde({ code: "minecraft.invalid_username" }, 400);
    return bloquea ? responde({}, 403) : e ? responde({ id: e[1], name: e[0] }) : responde({}, 404);
  };
  return () => (globalThis.fetch = antes);
}
const staff = async (discord, nick, accion = "staff") => (await pide("POST", "/v1/partners/bot", { discord, nick, accion }, { Authorization: "Bearer clave-de-prueba" })).json();
const puesto = async (u) => (await (await pide("GET", "/v1/players/" + u)).json()).hat?.id ?? null;

test("staff: el casco se pone solo, es uno por persona y se quita al salir", async () => {
  const fin = conMojang({ Ana_CR: ANA, Beto: BETO });
  try {
    assert.equal((await gorro(ANA, "x_casco_staff")).status, 403, "sin ser staff no se puede");
    assert.equal((await reclama(ANA, "staff")).status, 400, "no se reclama");
    assert.deepEqual(await staff("900001", "ana_cr"), { estado: "staff_puesto", nick: "Ana_CR", antes: null });
    assert.equal(await puesto(ANA), "x_casco_staff");
    assert.deepEqual(await (await pide("GET", "/v1/players/" + ANA + "/claims")).json(), ["hat:x_casco_staff"]);
    assert.equal((await gorro(ANA, null)).status, 200); assert.equal((await gorro(ANA, "x_casco_staff")).status, 200);
    assert.equal((await staff("900002", "Ana_CR")).estado, "nick_ocupado");
    assert.deepEqual(await staff("900001", "Beto"), { estado: "staff_puesto", nick: "Beto", antes: "Ana_CR" });
    assert.deepEqual([await puesto(ANA), await puesto(BETO)], [null, "x_casco_staff"]);
    assert.deepEqual((await staff("0", "", "staff_lista")).discords, ["900001"]);
    assert.equal((await staff("900001", "", "staff_quitar")).estado, "staff_quitado");
    assert.equal(await puesto(BETO), null); assert.equal((await gorro(BETO, "x_casco_staff")).status, 403);
    assert.equal((await staff("900001", "NoExiste")).estado, "nick_no_existe"); assert.equal((await staff("900001", "a/../b")).estado, "nick_invalido");
  } finally { fin(); }
});

test("staff: si Mojang bloquea se usa el espejo, y si nadie responde no se cambia nada", async () => {
  let fin = conMojang({ Beto: BETO }, { bloquea: true });
  try { assert.equal((await staff("900003", "beto")).nick, "Beto"); assert.equal((await staff("900003", "Nadie")).estado, "nick_no_existe"); } finally { fin(); }
  fin = conMojang({ Ana_CR: ANA }, { bloquea: true, espejo: false });
  try { assert.equal((await staff("900003", "Ana_CR")).estado, "sin_mojang"); assert.equal(await puesto(BETO), "x_casco_staff"); } finally { fin(); }
});

test("el casco va en la lista marcado como staff, para que el launcher lo enseñe solo a quien lo tiene", async () => {
  const l = await (await pide("GET", "/v1/partners")).json();
  assert.deepEqual([l.at(-1).id, l.at(-1).staff, l.at(-1).hats[0].id], ["staff", true, "x_casco_staff"]);
});

test("antes de su fecha un partner no existe en ningún lado", async () => {
  const FUTURO = { ...NUEVO, id: "futuro", name: "Sorpresa", desde: Math.floor(Date.now() / 1000) + 3600 };
  PARTNERS.push(FUTURO); env.ASSETS = { fetch: async () => new Response("archivo") };
  try {
    assert.doesNotMatch(await (await pide("GET", "/v1/partners")).text(), /futuro|Sorpresa|canal_nuevo/);
    assert.equal(await estado("/v1/partners/futuro/0.png"), 404); assert.equal(await estado("/v1/hats/x_nuevo_gorro.png"), 404);
    assert.deepEqual(await reclama(ANA, "futuro").then((r) => [r.status, r.error]), [400, "Ese partner no existe"]);
    FUTURO.desde -= 7200;
    assert.match(await (await pide("GET", "/v1/partners")).text(), /"futuro".*"soon":true/); assert.equal(await estado("/v1/partners/futuro/0.png"), 200);
  } finally { PARTNERS.pop(); }
});

test("staff: el Owner puede pasar a otra persona un nick que estaba en su cuenta", async () => {
  const fin = conMojang({ Ana_CR: ANA, Beto: BETO }), da = async (discord, nick, mover) => (await pide("POST", "/v1/partners/bot", { discord, nick, mover, accion: "staff" }, { Authorization: "Bearer clave-de-prueba" })).json();
  try {
    await da("900001", "Ana_CR"); await da("900001", "Beto"); // el Owner puso los dos desde su cuenta: quedó solo Beto
    assert.equal((await da("900002", "Beto")).estado, "nick_ocupado"); assert.equal((await da("900002", "Beto", "true")).estado, "nick_ocupado");
    assert.deepEqual(await da("900002", "Beto", true), { estado: "staff_puesto", nick: "Beto", antes: null });
    await da("900001", "Ana_CR");
    assert.deepEqual([await puesto(ANA), await puesto(BETO)], ["x_casco_staff", "x_casco_staff"]);
    assert.deepEqual((await staff("0", "", "staff_lista")).discords.sort(), ["900001", "900002"]);
  } finally { fin(); }
});
