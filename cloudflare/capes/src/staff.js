// Casco del staff: lo entrega TiquiBot con /staff nick:<nick de Minecraft>.
// El bot comprueba el rol en Discord; aquí se busca el nick, se entrega el casco y se pone de una vez.
// Cada persona del staff tiene un solo nick: si lo cambia, el casco se muda. Si sale del staff, se quita.

import { STAFF_HATS } from "./exclusivos.js";

const CASCO = STAFF_HATS[0].id, ITEM = "hat:" + CASCO;
const NICK = /^[A-Za-z0-9_]{2,16}$/;

const FUENTES = [
  async (n) => leer(await pedir("https://api.minecraftservices.com/minecraft/profile/lookup/name/" + n), (j) => j),
  async (n) => leer(await pedir("https://api.mojang.com/users/profiles/minecraft/" + n), (j) => j),
  // Mojang a veces bloquea las IPs de Cloudflare; este espejo público responde lo mismo.
  async (n) => {
    const r = await pedir("https://playerdb.co/api/player/minecraft/" + n);
    if (r.status === 400) return (await r.json()).code === "minecraft.invalid_username" ? null : undefined;
    return leer(r, (j) => ({ id: j.data?.player?.raw_id, name: j.data?.player?.username }));
  },
];
const pedir = (u) => fetch(u, { headers: { Accept: "application/json" }, signal: AbortSignal.timeout(5000) });
/** Perfil, null si el nick no existe, o undefined si esta fuente no sirvió. */
async function leer(r, saca) {
  if (r.status === 404 || r.status === 204) return null;
  if (!r.ok) return undefined;
  const { id, name } = saca(await r.json()) ?? {}, uuid = String(id ?? "").replace(/-/g, "").toLowerCase();
  return /^[0-9a-f]{32}$/.test(uuid) && NICK.test(name ?? "") ? { uuid, nick: name } : undefined;
}

/** { uuid, nick } o null si no existe. Lanza un error si nadie respondió. */
export async function buscarNick(nick) {
  for (const fuente of FUENTES) {
    try {
      const p = await fuente(nick);
      if (p !== undefined) return p;
    } catch (e) {
      console.error(e.message);
    }
  }
  throw new Error("Nadie respondió por el nick");
}

const quitarSql = (env, uuid) => [
  env.DB.prepare("DELETE FROM claims WHERE uuid = ? AND item = ?").bind(uuid, ITEM),
  env.DB.prepare("DELETE FROM hats WHERE uuid = ? AND hat = ?").bind(uuid, CASCO),
];

/** mover = lo reparte el Owner: si el nick estaba ligado a otra cuenta, pasa a esta. */
export async function ponerStaff(env, discord, nick, ahora, mover = false) {
  if (!NICK.test(String(nick ?? ""))) return { estado: "nick_invalido" };
  let p;
  try {
    p = await buscarNick(nick);
  } catch (e) {
    console.error(e.message);
    return { estado: "sin_mojang" };
  }
  if (!p) return { estado: "nick_no_existe", nick };
  const otro = await env.DB.prepare("SELECT discord FROM staff WHERE uuid = ?").bind(p.uuid).first();
  if (otro && otro.discord !== String(discord) && !mover) return { estado: "nick_ocupado", nick: p.nick };
  const antes = await env.DB.prepare("SELECT uuid, nick FROM staff WHERE discord = ?").bind(String(discord)).first();
  const cambia = antes && antes.uuid !== p.uuid;
  await env.DB.batch([
    ...(cambia ? quitarSql(env, antes.uuid) : []),
    env.DB.prepare("DELETE FROM staff WHERE uuid = ? AND discord <> ?").bind(p.uuid, String(discord)),
    env.DB.prepare("INSERT INTO staff (discord, uuid, nick, at) VALUES (?, ?, ?, ?) ON CONFLICT(discord) DO UPDATE SET uuid = excluded.uuid, nick = excluded.nick, at = excluded.at").bind(String(discord), p.uuid, p.nick, ahora),
    env.DB.prepare("INSERT OR IGNORE INTO claims (uuid, item, partner, at) VALUES (?, ?, 'staff', ?)").bind(p.uuid, ITEM, ahora),
    env.DB.prepare("INSERT INTO hats (uuid, hat, updated) VALUES (?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET hat = excluded.hat, updated = excluded.updated").bind(p.uuid, CASCO, ahora),
  ]);
  return { estado: "staff_puesto", nick: p.nick, antes: cambia ? antes.nick : null };
}

export async function quitarStaff(env, discord) {
  const a = await env.DB.prepare("SELECT uuid, nick FROM staff WHERE discord = ?").bind(String(discord)).first();
  if (!a) return { estado: "staff_nada" };
  await env.DB.batch([...quitarSql(env, a.uuid), env.DB.prepare("DELETE FROM staff WHERE discord = ?").bind(String(discord))]);
  return { estado: "staff_quitado", nick: a.nick };
}

/** Cuentas de Discord con casco, para que el bot revise quién sigue en el staff. */
export async function listaStaff(env) {
  const { results } = await env.DB.prepare("SELECT discord FROM staff").all();
  return { estado: "staff_lista", discords: results.map((r) => r.discord) };
}
