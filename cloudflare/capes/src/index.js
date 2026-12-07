// Servidor de capas de TiquiLauncher.
//
// - Las imágenes de las capas se sirven como archivos estáticos: /v1/capes/<id>.png
// - Cualquiera puede preguntar qué capa usa un jugador: GET /v1/players/<uuid>
// - Para cambiar TU capa hay que demostrar que eres dueño de la cuenta. Se usa el mismo
//   sistema que los servidores de Minecraft (sessionserver "join" + "hasJoined"): el launcher
//   le dice a Mojang "me uno al servidor <serverId>" con su sesión, y este servidor le pregunta
//   a Mojang si ese jugador se unió. Así el token de Microsoft NUNCA llega aquí.
//
// Secreto necesario:  npx wrangler secret put CAPES_SECRET   (cualquier texto largo al azar)
// Base de datos D1:   binding "DB" (ver wrangler.toml y schema.sql)

import { CAPES } from "./capes.js";

const CHALLENGE_TTL = 120; // segundos que vale un desafío

const json = (data, status = 200, extra = {}) =>
  new Response(JSON.stringify(data), {
    status,
    headers: { "Content-Type": "application/json", "Access-Control-Allow-Origin": "*", ...extra },
  });

const UUID_RE = /^[0-9a-f]{32}$/;
const NAME_RE = /^[A-Za-z0-9_]{1,16}$/;

function normUuid(s) {
  const u = String(s || "").toLowerCase().replace(/-/g, "");
  return UUID_RE.test(u) ? u : null;
}

async function hmacHex(secret, text) {
  const key = await crypto.subtle.importKey("raw", new TextEncoder().encode(secret), { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
  const sig = await crypto.subtle.sign("HMAC", key, new TextEncoder().encode(text));
  return [...new Uint8Array(sig)].map((b) => b.toString(16).padStart(2, "0")).join("");
}

/** serverId que el launcher le manda a Mojang: depende de la hora y del secreto (no se puede inventar). */
async function serverIdFor(env, ts) {
  return (await hmacHex(env.CAPES_SECRET, `tiquicapes:${ts}`)).slice(0, 40);
}

export default {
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

    if (path === "/") return new Response("TiquiLauncher · Capas 🐸");

    // Catálogo de capas
    if (request.method === "GET" && path === "/v1/capes") {
      return json(CAPES, 200, { "Cache-Control": "public, max-age=300" });
    }

    // Capa de un jugador
    const m = path.match(/^\/v1\/players\/([0-9a-fA-F-]{32,36})$/);
    if (request.method === "GET" && m) {
      const uuid = normUuid(m[1]);
      if (!uuid) return json({ error: "UUID inválido" }, 400);
      const row = await env.DB.prepare("SELECT cape FROM capes WHERE uuid = ?").bind(uuid).first();
      const cape = row && CAPES.some((c) => c.id === row.cape) ? row.cape : null;
      return json({ cape }, 200, { "Cache-Control": "public, max-age=60" });
    }

    // Desafío para demostrar quién eres
    if (request.method === "GET" && path === "/v1/auth/challenge") {
      if (!env.CAPES_SECRET) return json({ error: "Servidor sin configurar" }, 500);
      const ts = Math.floor(Date.now() / 1000);
      return json({ ts, serverId: await serverIdFor(env, ts) }, 200, { "Cache-Control": "no-store" });
    }

    // Cambiar mi capa: { name, ts, cape } (cape = null para quitarla)
    if (request.method === "PUT" && path === "/v1/me/cape") {
      if (!env.CAPES_SECRET) return json({ error: "Servidor sin configurar" }, 500);
      let body;
      try {
        body = await request.json();
      } catch {
        return json({ error: "JSON inválido" }, 400);
      }
      const { name, ts, cape } = body || {};
      if (!NAME_RE.test(String(name))) return json({ error: "Nombre inválido" }, 400);
      if (cape !== null && !CAPES.some((c) => c.id === cape)) return json({ error: "Esa capa no existe" }, 400);
      const now = Math.floor(Date.now() / 1000);
      if (!Number.isInteger(ts) || ts > now + 5 || now - ts > CHALLENGE_TTL) {
        return json({ error: "El desafío venció, inténtalo de nuevo" }, 400);
      }
      const serverId = await serverIdFor(env, ts);
      const check = await fetch(
        `https://sessionserver.mojang.com/session/minecraft/hasJoined?username=${encodeURIComponent(name)}&serverId=${serverId}`,
      );
      if (check.status !== 200) return json({ error: "Mojang no confirmó tu sesión" }, 401);
      const profile = await check.json();
      const uuid = normUuid(profile.id);
      if (!uuid) return json({ error: "Respuesta inesperada de Mojang" }, 502);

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

    return json({ error: "No encontrado" }, 404);
  },
};
