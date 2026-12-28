// Campañas de partners.
//
// - Una activación = un directo. Cada partner tiene ACTIVACIONES por mes (hora de Costa Rica).
// - Solo se activa con el directo encendido; si no, no gasta.
// - Cada minuto se le pregunta a Twitch por los que tienen una activación abierta. Si el directo se
//   corta hay GRACIA segundos para volver sin gastar otra.
// - Al cerrarse ya no se puede reclamar, pero lo reclamado se conserva.
// - Si Twitch falla no se cierra nada; MAXIMO evita que quede abierta para siempre.
//
// Tablas partner_owners, activations y claims: ver schema.sql.

import { PARTNERS, anunciado, partner, claves, siluetas } from "./partners.js";
import { STAFF_HATS } from "./exclusivos.js";
import { enVivo } from "./twitch.js";

export const ACTIVACIONES = 3;
export const GRACIA = 600;
export const MAXIMO = 12 * 3600;
const CR = -6 * 3600; // Costa Rica no cambia de hora

/** Mes de Costa Rica: "2026-12". */
export const mes = (ahora) => new Date((ahora + CR) * 1000).toISOString().slice(0, 7);

/** Cuándo empieza el mes siguiente en Costa Rica (segundos). */
export function proximoMes(ahora) {
  const d = new Date((ahora + CR) * 1000);
  return Date.UTC(d.getUTCFullYear(), d.getUTCMonth() + 1, 1) / 1000 - CR;
}

const abierta = (env, id) => env.DB.prepare("SELECT * FROM activations WHERE partner = ? AND ended IS NULL").bind(id).first();

async function usadas(env, id, ahora) {
  const r = await env.DB.prepare("SELECT COUNT(*) AS n FROM activations WHERE partner = ? AND month = ?").bind(id, mes(ahora)).first();
  return r.n;
}

/** De qué partner es esta cuenta de Discord. */
export async function partnerDe(env, discord) {
  const r = await env.DB.prepare("SELECT partner FROM partner_owners WHERE discord = ?").bind(String(discord)).first();
  return r ? partner(r.partner) : null;
}

const quedan = async (env, id, ahora) => Math.max(0, ACTIVACIONES - (await usadas(env, id, ahora)));

/**
 * Abre los reclamos. Devuelve { estado, quedan, ... } con estado:
 * "activada", "reabierta" (mismo directo: no gasta), "ya_activa", "sin_directo", "sin_activaciones" o "twitch".
 */
export async function activar(env, p, ahora) {
  if (!anunciado(p, ahora)) return { estado: "aun_no", desde: p.desde, quedan: await quedan(env, p.id, ahora) };
  if (await abierta(env, p.id)) return { estado: "ya_activa", quedan: await quedan(env, p.id, ahora) };
  let vivo;
  try {
    vivo = (await enVivo(env, [p.twitch], ahora)).get(p.twitch.toLowerCase());
  } catch (e) {
    console.error(e.message);
    return { estado: "twitch", quedan: await quedan(env, p.id, ahora) };
  }
  if (!vivo) return { estado: "sin_directo", quedan: await quedan(env, p.id, ahora) };

  // El mismo directo ya se había activado (la cerró sin querer): se reabre sin gastar, salvo que pasara el tope.
  const r = await env.DB.prepare(
    "UPDATE activations SET ended = NULL, last_live = ? WHERE partner = ? AND stream = ? AND ended IS NOT NULL AND started > ?",
  ).bind(ahora, p.id, vivo.id, ahora - MAXIMO).run();
  if (r.meta.changes) return { estado: "reabierta", quedan: await quedan(env, p.id, ahora) };

  // En una sola instrucción, para que dos comandos a la vez no gasten dos ni pasen del límite.
  const n = await env.DB.prepare(
    `INSERT OR IGNORE INTO activations (partner, month, stream, started, last_live)
     SELECT ?1, ?2, ?3, ?4, ?4 WHERE (SELECT COUNT(*) FROM activations WHERE partner = ?1 AND month = ?2) < ?5`,
  ).bind(p.id, mes(ahora), vivo.id, ahora, ACTIVACIONES).run();
  if (n.meta.changes) return { estado: "activada", quedan: await quedan(env, p.id, ahora) };
  if (await abierta(env, p.id)) return { estado: "ya_activa", quedan: await quedan(env, p.id, ahora) };
  return { estado: "sin_activaciones", quedan: 0, renueva: proximoMes(ahora) };
}

export async function desactivar(env, p, ahora) {
  const r = await env.DB.prepare("UPDATE activations SET ended = ? WHERE partner = ? AND ended IS NULL").bind(ahora, p.id).run();
  return { estado: r.meta.changes ? "desactivada" : "no_activa", quedan: await quedan(env, p.id, ahora) };
}

/** Resumen para el partner: cuántas personas reclamaron, nunca quiénes. */
export async function resumen(env, p, ahora) {
  const [a, c] = await Promise.all([
    abierta(env, p.id),
    env.DB.prepare("SELECT COUNT(DISTINCT uuid) AS n FROM claims WHERE partner = ?").bind(p.id).first(),
  ]);
  return { estado: a ? "activa" : "no_activa", desde: a?.started ?? null, quedan: await quedan(env, p.id, ahora), renueva: proximoMes(ahora), personas: c.n };
}

/** Cada minuto: cierra las activaciones cuyo directo terminó. Sin activaciones abiertas no llama a Twitch. */
export async function revisar(env, ahora) {
  const { results } = await env.DB.prepare("SELECT * FROM activations WHERE ended IS NULL").all();
  if (!results.length) return { abiertas: 0, cerradas: 0 };
  const canal = (a) => PARTNERS.find((p) => p.id === a.partner)?.twitch.toLowerCase();
  let vivos = null;
  try {
    vivos = await enVivo(env, results.map(canal).filter(Boolean), ahora);
  } catch (e) {
    console.error(e.message); // Twitch caído: solo cuenta el tope
  }
  let cerradas = 0;
  for (const a of results) {
    const vivo = vivos?.has(canal(a)), vencida = ahora - a.started >= MAXIMO;
    if (vencida || !canal(a) || (vivos && !vivo && ahora - a.last_live >= GRACIA)) {
      await env.DB.prepare("UPDATE activations SET ended = ? WHERE id = ?").bind(ahora, a.id).run();
      cerradas++;
    } else if (vivo) {
      await env.DB.prepare("UPDATE activations SET last_live = ? WHERE id = ?").bind(ahora, a.id).run();
    }
  }
  return { abiertas: results.length - cerradas, cerradas };
}

/** ¿Se puede reclamar ahora? El tope también se comprueba aquí, por si el reloj de cada minuto fallara. */
export async function reclamable(env, id, ahora) {
  const a = await abierta(env, id);
  return !!a && ahora - a.started < MAXIMO;
}

/** ¿Ya se puede ver lo que trae? Un partner oculto se revela con su primera activación, y así se queda. */
export async function revelado(env, p) {
  if (!p.oculto) return true;
  return !!(await env.DB.prepare("SELECT 1 AS si FROM activations WHERE partner = ? LIMIT 1").bind(p.id).first());
}

/**
 * Partners visibles, con sus exclusivos y si están en vivo. De uno oculto solo salen las siluetas:
 * ni nombres ni ids, para que nadie los descubra antes. Al final va el casco del staff, que el
 * launcher solo le enseña a quien lo tiene.
 */
export async function listar(env, ahora) {
  const visibles = PARTNERS.filter((p) => p.visible && !p.ensayo && anunciado(p, ahora));
  const { results } = await env.DB.prepare("SELECT partner, started FROM activations WHERE ended IS NULL").all();
  const vivos = new Set(results.filter((a) => ahora - a.started < MAXIMO).map((a) => a.partner));
  const vistos = await Promise.all(visibles.map((p) => revelado(env, p)));
  const lista = visibles.map((p, i) => !vistos[i] ? {
    id: p.id, name: p.name, twitch: p.twitch, color: p.color, live: false, soon: true, silhouettes: siluetas(p),
    capes: [], wings: [], hats: [], pets: [],
  } : {
    id: p.id, name: p.name, twitch: p.twitch, color: p.color, live: vivos.has(p.id),
    capes: p.capes ?? [], wings: p.wings ?? [], hats: p.hats ?? [], pets: p.pets ?? [],
  });
  return [...lista, { id: "staff", name: "Staff de TiquiLauncher", twitch: "tiquilauncher", color: "#ffc21f", live: false, staff: true, capes: [], wings: [], hats: STAFF_HATS, pets: [] }];
}

export async function reclamar(env, uuid, p, ahora) {
  const items = claves(p);
  if (items.length) {
    await env.DB.batch(items.map((i) => env.DB.prepare("INSERT OR IGNORE INTO claims (uuid, item, partner, at) VALUES (?, ?, ?, ?)").bind(uuid, i, p.id, ahora)));
  }
  return items;
}

export async function reclamados(env, uuid) {
  const { results } = await env.DB.prepare("SELECT item FROM claims WHERE uuid = ?").bind(uuid).all();
  return results.map((r) => r.item);
}

export const tiene = async (env, uuid, item) =>
  !!(await env.DB.prepare("SELECT 1 AS si FROM claims WHERE uuid = ? AND item = ?").bind(uuid, item).first());
