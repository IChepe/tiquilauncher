// Servidor de capas de TiquiLauncher.
//
// - Las imágenes de las capas se sirven como archivos estáticos: /v1/capes/<id>.png (64×32),
//   <id>.hd.png (textura completa) y <id>.anim.png (fotogramas de las animadas).
// - Las alas igual: /v1/wings/<id>.png (un ala; fotogramas uno debajo del otro) y el catálogo
//   en /v1/wings. Capa y alas son independientes: se pueden usar las dos juntas.
// - Los sombreros igual: /v1/hats/<id>.json (modelo), <id>.png (textura), <id>.mini.png (miniatura)
//   y el catálogo en /v1/hats.
// - Las mascotas igual: /v1/pets/<id>.json|.png|.mini.png, sus accesorios en /v1/pets/acc/ y el
//   catálogo (mascotas, colores y accesorios) en /v1/pets.
// - Cualquiera puede preguntar qué capa usa un jugador: GET /v1/players/<uuid>
// - Para cambiar TU capa hay que demostrar que eres dueño de la cuenta, con el certificado de
//   jugador que Mojang le da a cada cuenta (el mismo que Minecraft usa para firmar el chat):
//     1. El launcher le pide su certificado a Mojang (el token de Microsoft solo va a Mojang).
//     2. Firma la petición con la llave privada del certificado.
//     3. Aquí se comprueba que Mojang firmó ese certificado para ese UUID (con las llaves públicas
//        de Mojang, guardadas en mojang-keys.js) y que la petición está firmada con él.
//   No hace falta llamar a Mojang desde aquí (Mojang bloquea las IPs de Cloudflare).
//
// - Los partners (streamers) tienen cosméticos exclusivos: GET /v1/partners. Se reclaman con
//   PUT /v1/me/claim mientras transmiten, y sin reclamarlos no se pueden poner. Ver campanas.js.
//
// Base de datos D1: binding "DB" (ver wrangler.toml y schema.sql)

import { CAPES } from "./capes.js";
import { WINGS } from "./wings.js";
import { HATS } from "./hats.js";
import { MUNDO, delMundo } from "./mundo.js";
import { PETS, PET_ACCESSORIES, PET_COLORS } from "./pets.js";
import { MOJANG_KEYS } from "./mojang-keys.js";
import { PARTNERS, anunciado, clave, duenoDe, esExclusivo, exclusivos, partner } from "./partners.js";
import { listaStaff, ponerStaff, quitarStaff } from "./staff.js";
import { activar, desactivar, listar, partnerDe, reclamable, reclamados, reclamar, resumen, revelado, revisar, tiene } from "./campanas.js";

const MAX_SKEW = 300; // segundos de diferencia de reloj aceptados

const json = (data, status = 200, extra = {}) =>
  new Response(JSON.stringify(data), {
    status,
    headers: { "Content-Type": "application/json", "Access-Control-Allow-Origin": "*", ...extra },
  });

const UUID_RE = /^[0-9a-f]{32}$/;

function normUuid(s) {
  const u = String(s || "").toLowerCase().replace(/-/g, "");
  return UUID_RE.test(u) ? u : null;
}

function b64(s) {
  const bin = atob(String(s));
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

/** "2026-12-08T04:13:21.456183Z" → milisegundos (Mojang manda microsegundos; Java los trunca). */
export function isoToMs(s) {
  const m = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2}):(\d{2})(?:\.(\d+))?Z$/.exec(String(s));
  if (!m) return NaN;
  const ms = m[7] ? Number((m[7] + "00").slice(0, 3)) : 0;
  return Date.UTC(+m[1], +m[2] - 1, +m[3], +m[4], +m[5], +m[6], ms);
}

let mojangKeys = null;
async function getMojangKeys() {
  if (!mojangKeys) {
    mojangKeys = await Promise.all(
      MOJANG_KEYS.map((k) =>
        crypto.subtle.importKey("spki", b64(k), { name: "RSASSA-PKCS1-v1_5", hash: "SHA-1" }, false, ["verify"]),
      ),
    );
  }
  return mojangKeys;
}

/**
 * ¿Mojang firmó esta llave pública para este jugador? Es lo mismo que comprueba un servidor de
 * Minecraft: SHA1withRSA sobre uuid (16 bytes) + expiresAt en ms (8 bytes) + llave pública (DER).
 */
export async function signedByMojang(uuidHex, expiresMs, spki, signature, keys = null) {
  const payload = new Uint8Array(24 + spki.length);
  for (let i = 0; i < 16; i++) payload[i] = parseInt(uuidHex.substr(i * 2, 2), 16);
  new DataView(payload.buffer).setBigInt64(16, BigInt(expiresMs));
  payload.set(spki, 24);
  for (const key of keys ?? (await getMojangKeys())) {
    if (await crypto.subtle.verify("RSASSA-PKCS1-v1_5", key, signature, payload)) return true;
  }
  return false;
}

/** Mensaje que firma el launcher para cambiar la capa. */
export const message = (uuid, ts, cape) => `tiquicapes:${uuid}:${ts}:${cape ?? ""}`;
/** Mensaje que firma el launcher para cambiar las alas. */
export const wingsMessage = (uuid, ts, wings) => `tiquiwings:${uuid}:${ts}:${wings ?? ""}`;

/** Mensaje que firma el launcher para cambiar el sombrero. */
export const hatMessage = (uuid, ts, hat) => `tiquihat:${uuid}:${ts}:${hat ?? ""}`;

/** Mensaje que firma el launcher para cambiar la mascota. */
export const petMessage = (uuid, ts, pet) => `tiquipet:${uuid}:${ts}:${pet ?? ""}`;

/** Mensaje que firma el launcher para reclamar los exclusivos de un partner. */
export const claimMessage = (uuid, ts, partner) => `tiquiclaim:${uuid}:${ts}:${partner ?? ""}`;

const buscar = (lista, tipo, id) => lista.find((x) => x.id === id) ?? delMundo(tipo, id) ?? exclusivos(tipo).find((x) => x.id === id);

const PET_SIZES = { chica: 0.8, normal: 1, grande: 1.2 };
/**
 * Mascota con su personalización en un solo texto: "id:color:accesorio:lado:tamaño"
 * (accesorio "-" = ninguno; lado "d" o "i"). Devuelve lo que el mod necesita, o null si algo no existe.
 */
export function petInfo(value) {
  const p = String(value).split(":");
  if (p.length !== 5) return null;
  const pet = buscar(PETS, "pet", p[0]), color = PET_COLORS.findIndex((c) => c.id === p[1]);
  const acc = p[2] === "-" ? null : PET_ACCESSORIES.find((a) => a.id === p[2]);
  if (!pet || color < 0 || acc === undefined || !/^[di]$/.test(p[3]) || !Object.hasOwn(PET_SIZES, p[4])) return null;
  return { id: pet.id, rev: pet.rev, color, acc: acc && { id: acc.id, rev: acc.rev }, lado: p[3], tam: PET_SIZES[p[4]], valor: String(value) };
}

/** Lo que el mod necesita para dibujar unas alas. */
const wingInfo = (w) => ({
  id: w.id, w: w.w, h: w.h, rootX: w.rootX, rootY: w.rootY, joint: w.joint,
  layers: w.layers, frames: w.frames, frameMs: w.frameMs, flap: w.flap, glowMask: w.glowMask, size: w.size,
});

/**
 * Comprueba una petición firmada con el certificado de Mojang del jugador:
 * { uuid, ts, [field], publicKey, expiresAt, keySignature, signature }   ([field] = null para quitar)
 * Devuelve { uuid, value, now } o una Response de error.
 */
async function verifySigned(request, field, exists, missing, makeMessage) {
  let body;
  try {
    body = await request.json();
  } catch {
    return json({ error: "JSON inválido" }, 400);
  }
  const { ts, publicKey, expiresAt, keySignature, signature } = body || {};
  const value = body?.[field] ?? null;
  const uuid = normUuid(body?.uuid);
  if (!uuid) return json({ error: "UUID inválido" }, 400);
  if (value !== null && !exists(value)) return json({ error: missing }, 400);
  const now = Math.floor(Date.now() / 1000);
  if (!Number.isInteger(ts) || Math.abs(now - ts) > MAX_SKEW) {
    return json({ error: "La hora de tu computadora no coincide; revisa el reloj" }, 400);
  }
  const expiresMs = isoToMs(expiresAt);
  if (!Number.isFinite(expiresMs) || expiresMs < Date.now()) {
    return json({ error: "Tu certificado de Mojang venció; inténtalo de nuevo" }, 400);
  }
  let ok = false;
  try {
    const spki = b64(publicKey);
    if (spki.length > 1024) throw new Error("llave muy grande");
    if (!(await signedByMojang(uuid, expiresMs, spki, b64(keySignature)))) {
      return json({ error: "El certificado no es de Mojang" }, 401);
    }
    const playerKey = await crypto.subtle.importKey("spki", spki, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["verify"]);
    ok = await crypto.subtle.verify(
      "RSASSA-PKCS1-v1_5",
      playerKey,
      b64(signature),
      new TextEncoder().encode(makeMessage(uuid, ts, value)),
    );
  } catch {
    return json({ error: "Firma inválida" }, 400);
  }
  if (!ok) return json({ error: "La firma no coincide" }, 401);
  return { uuid, value, now };
}

/** Un exclusivo solo se lo pone quien lo reclamó. Devuelve la Response de error, o null si puede. */
async function sinReclamar(env, uuid, tipo, id) {
  if (id === null || !esExclusivo(tipo, id) || (await tiene(env, uuid, clave(tipo, id)))) return null;
  return json({ error: "Ese cosmético es exclusivo: reclámalo primero" }, 403);
}

/** Compara sin revelar por el tiempo cuánto coincide. */
async function mismaClave(a, b) {
  const h = async (s) => new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(s)));
  const [x, y] = await Promise.all([h(a), h(b)]);
  let d = 0;
  for (let i = 0; i < x.length; i++) d |= x[i] ^ y[i];
  return d === 0;
}

/**
 * Lo que pide TiquiBot, con la clave CAMPAIGN_KEY: { discord, accion: "activar" | "desactivar" | "estado" }
 * de los partners, o { accion: "staff", discord, nick, mover }, "staff_quitar" y "staff_lista" del casco del staff.
 */
async function delBot(request, env) {
  const auth = request.headers.get("Authorization") ?? "";
  if (!env.CAMPAIGN_KEY || !(await mismaClave(auth, "Bearer " + env.CAMPAIGN_KEY))) return json({ error: "No autorizado" }, 401);
  let b;
  try {
    b = await request.json();
  } catch {
    return json({ error: "JSON inválido" }, 400);
  }
  if (b?.accion === "staff_lista") return json(await listaStaff(env));
  if (/^staff(_quitar)?$/.test(b?.accion) && /^\d{5,20}$/.test(String(b.discord))) {
    return json(b.accion === "staff" ? await ponerStaff(env, b.discord, b.nick, Math.floor(Date.now() / 1000), b.mover === true) : await quitarStaff(env, b.discord));
  }
  const hacer = Object.hasOwn(ACCIONES, b?.accion ?? "") ? ACCIONES[b.accion] : null;
  if (!hacer || !/^\d{5,20}$/.test(String(b.discord))) return json({ error: "Petición inválida" }, 400);
  const p = await partnerDe(env, b.discord);
  if (!p) return json({ estado: "no_partner" });
  return json({ partner: p.name, twitch: p.twitch, ensayo: !!p.ensayo, ...(await hacer(env, p, Math.floor(Date.now() / 1000))) });
}
const ACCIONES = { activar, desactivar, estado: resumen };

export default {
  async scheduled(event, env, ctx) {
    ctx.waitUntil(revisar(env, Math.floor(Date.now() / 1000)).catch((e) => console.error(e.message)));
  },

  async fetch(request, env) {
    const url = new URL(request.url);
    const path = url.pathname;

    if (request.method === "OPTIONS") {
      return new Response(null, {
        headers: {
          "Access-Control-Allow-Origin": "*",
          "Access-Control-Allow-Methods": "GET, PUT",
          "Access-Control-Allow-Headers": "Content-Type",
        },
      });
    }

    // Archivos de los exclusivos (ver run_worker_first en wrangler.toml): si el partner sigue oculto, no existen.
    const x = path.match(/^\/v1\/(?:capes|wings|hats|pets)\/(x_[a-z0-9_]+)\.(?:(?:mini|hd|anim)\.)?(?:png|json)$/);
    if (x) {
      const p = duenoDe(x[1]);
      if (p && !(await revelado(env, p))) return json({ error: "No encontrado" }, 404, { "Cache-Control": "no-store" });
      return env.ASSETS.fetch(request);
    }

    // Siluetas de un partner: tampoco existen antes de su fecha.
    const sil = path.match(/^\/v1\/partners\/([a-z0-9_]+)\/\d+\.png$/);
    if (sil) {
      const p = PARTNERS.find((q) => q.id === sil[1]);
      if (!p?.visible || !anunciado(p, Math.floor(Date.now() / 1000))) return json({ error: "No encontrado" }, 404, { "Cache-Control": "no-store" });
      return env.ASSETS.fetch(request);
    }

    if (path === "/") return new Response("TiquiLauncher · Capas 🐸");

    // Catálogo de capas
    if (request.method === "GET" && path === "/v1/capes") {
      return json(CAPES, 200, { "Cache-Control": "public, max-age=300" });
    }

    // Catálogo de alas
    if (request.method === "GET" && path === "/v1/wings") {
      return json(WINGS, 200, { "Cache-Control": "public, max-age=300" });
    }

    // Catálogo de sombreros
    if (request.method === "GET" && path === "/v1/hats") {
      return json(HATS, 200, { "Cache-Control": "public, max-age=300" });
    }

    // Catálogo de mascotas
    if (request.method === "GET" && path === "/v1/pets") {
      return json({ pets: PETS, colors: PET_COLORS, accessories: PET_ACCESSORIES }, 200, { "Cache-Control": "public, max-age=300" });
    }

    // International Update: las piezas de un país
    const pais = path.match(/^\/v1\/world\/([a-z]{2})$/);
    if (request.method === "GET" && pais) {
      if (!Object.hasOwn(MUNDO, pais[1])) return json({ error: "No encontrado" }, 404);
      return json(MUNDO[pais[1]], 200, { "Cache-Control": "public, max-age=300" });
    }

    // Partners con sus exclusivos, y si se pueden reclamar ahora
    if (request.method === "GET" && path === "/v1/partners") {
      return json(await listar(env, Math.floor(Date.now() / 1000)), 200, { "Cache-Control": "public, max-age=30" });
    }

    // Exclusivos que ya reclamó un jugador: ["hat:id", ...]
    const mc = path.match(/^\/v1\/players\/([0-9a-fA-F-]{32,36})\/claims$/);
    if (request.method === "GET" && mc) {
      const uuid = normUuid(mc[1]);
      if (!uuid) return json({ error: "UUID inválido" }, 400);
      return json(await reclamados(env, uuid), 200, { "Cache-Control": "no-store" });
    }

    // Reclamar los exclusivos de un partner: petición firmada con { claim: "id del partner" }
    if (request.method === "PUT" && path === "/v1/me/claim") {
      const v = await verifySigned(request, "claim", (id) => partner(id) !== null && anunciado(partner(id), Math.floor(Date.now() / 1000)), "Ese partner no existe", claimMessage);
      if (v instanceof Response) return v;
      const p = v.value === null ? null : partner(v.value);
      if (!p) return json({ error: "Falta el partner" }, 400);
      if (!(await reclamable(env, p.id, v.now))) return json({ error: `${p.name} no está en vivo ahora` }, 409);
      return json({ uuid: v.uuid, items: await reclamar(env, v.uuid, p, v.now) });
    }

    if (request.method === "POST" && path === "/v1/partners/bot") return delBot(request, env);

    // Capa, alas, sombrero y mascota de un jugador
    const m = path.match(/^\/v1\/players\/([0-9a-fA-F-]{32,36})$/);
    if (request.method === "GET" && m) {
      const uuid = normUuid(m[1]);
      if (!uuid) return json({ error: "UUID inválido" }, 400);
      const [row, wrow, hrow, prow] = await env.DB.batch([
        env.DB.prepare("SELECT cape FROM capes WHERE uuid = ?").bind(uuid),
        env.DB.prepare("SELECT wings FROM wings WHERE uuid = ?").bind(uuid),
        env.DB.prepare("SELECT hat FROM hats WHERE uuid = ?").bind(uuid),
        env.DB.prepare("SELECT pet FROM pets WHERE uuid = ?").bind(uuid),
      ]).then((rs) => rs.map((r) => r.results?.[0] ?? null));
      const info = row && buscar(CAPES, "cape", row.cape);
      // scale/frames/frameMs: cómo cargar <id>.hd.png y <id>.anim.png (mod 1.1+; el 1.0 solo lee "cape").
      const body = info
        ? { cape: info.id, scale: info.scale, frames: info.frames, frameMs: info.frameMs ?? 100 }
        : { cape: null };
      // Alas (mod 1.3+): todo lo que el mod necesita para dibujarlas, sin pedir el catálogo.
      const wing = wrow && buscar(WINGS, "wings", wrow.wings);
      body.wings = wing ? wingInfo(wing) : null;
      // Sombrero (TiquiClient 1.1+): el modelo está en /v1/hats/<id>.json; rev cambia si se rediseña.
      const hat = hrow && buscar(HATS, "hat", hrow.hat);
      body.hat = hat ? { id: hat.id, rev: hat.rev } : null;
      // Mascota (TiquiClient 1.2+ y TiquiCapes 2.1+): el modelo está en /v1/pets/<id>.json.
      body.pet = prow ? petInfo(prow.pet) : null;
      return json(body, 200, { "Cache-Control": "public, max-age=60" });
    }

    // Cambiar mi capa:
    // { uuid, ts, cape, publicKey, expiresAt, keySignature, signature }   (cape = null para quitarla)
    if (request.method === "PUT" && path === "/v1/me/cape") {
      const v = await verifySigned(request, "cape", (id) => !!buscar(CAPES, "cape", id), "Esa capa no existe", message);
      if (v instanceof Response) return v;
      const { uuid, value: cape, now } = v;
      const falta = await sinReclamar(env, uuid, "cape", cape);
      if (falta) return falta;

      if (cape === null) {
        await env.DB.prepare("DELETE FROM capes WHERE uuid = ?").bind(uuid).run();
      } else {
        await env.DB.prepare(
          "INSERT INTO capes (uuid, cape, updated) VALUES (?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET cape = excluded.cape, updated = excluded.updated",
        )
          .bind(uuid, cape, now)
          .run();
      }
      return json({ uuid, cape });
    }

    // Cambiar mis alas: igual que la capa, con { wings } en vez de { cape }
    if (request.method === "PUT" && path === "/v1/me/wings") {
      const v = await verifySigned(request, "wings", (id) => !!buscar(WINGS, "wings", id), "Esas alas no existen", wingsMessage);
      if (v instanceof Response) return v;
      const { uuid, value: wings, now } = v;
      const falta = await sinReclamar(env, uuid, "wings", wings);
      if (falta) return falta;
      if (wings === null) {
        await env.DB.prepare("DELETE FROM wings WHERE uuid = ?").bind(uuid).run();
      } else {
        await env.DB.prepare(
          "INSERT INTO wings (uuid, wings, updated) VALUES (?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET wings = excluded.wings, updated = excluded.updated",
        )
          .bind(uuid, wings, now)
          .run();
      }
      return json({ uuid, wings });
    }

    // Cambiar mi sombrero: igual, con { hat }
    if (request.method === "PUT" && path === "/v1/me/hat") {
      const v = await verifySigned(request, "hat", (id) => !!buscar(HATS, "hat", id), "Ese sombrero no existe", hatMessage);
      if (v instanceof Response) return v;
      const { uuid, value: hat, now } = v;
      const falta = await sinReclamar(env, uuid, "hat", hat);
      if (falta) return falta;
      if (hat === null) {
        await env.DB.prepare("DELETE FROM hats WHERE uuid = ?").bind(uuid).run();
      } else {
        await env.DB.prepare(
          "INSERT INTO hats (uuid, hat, updated) VALUES (?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET hat = excluded.hat, updated = excluded.updated",
        )
          .bind(uuid, hat, now)
          .run();
      }
      return json({ uuid, hat });
    }

    // Cambiar mi mascota: igual, con { pet: "id:color:accesorio:lado:tamaño" }
    if (request.method === "PUT" && path === "/v1/me/pet") {
      const v = await verifySigned(request, "pet", (p) => typeof p === "string" && petInfo(p) !== null, "Esa mascota no existe", petMessage);
      if (v instanceof Response) return v;
      const { uuid, value: pet, now } = v;
      const falta = await sinReclamar(env, uuid, "pet", pet && pet.split(":")[0]);
      if (falta) return falta;
      if (pet === null) {
        await env.DB.prepare("DELETE FROM pets WHERE uuid = ?").bind(uuid).run();
      } else {
        await env.DB.prepare(
          "INSERT INTO pets (uuid, pet, updated) VALUES (?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET pet = excluded.pet, updated = excluded.updated",
        )
          .bind(uuid, pet, now)
          .run();
      }
      return json({ uuid, pet });
    }

    return json({ error: "No encontrado" }, 404);
  },
};
