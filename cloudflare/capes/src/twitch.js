// ¿Quién está en vivo? Usa la API de Twitch con la aplicación del proyecto (dato público).
// Secretos: TWITCH_ID y TWITCH_SECRET (wrangler secret put).

let token = null; // { valor, vence }

async function pedirToken(env, ahora) {
  if (token && token.vence > ahora + 300) return token.valor;
  const r = await fetch("https://id.twitch.tv/oauth2/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({ client_id: env.TWITCH_ID, client_secret: env.TWITCH_SECRET, grant_type: "client_credentials" }),
  });
  if (!r.ok) throw new Error("Twitch no dio permiso: " + r.status);
  const j = await r.json();
  token = { valor: j.access_token, vence: ahora + (j.expires_in ?? 3600) };
  return token.valor;
}

/**
 * Directos en curso: Map de canal (en minúsculas) → { id }.
 * Lanza un error si Twitch no responde: nunca se debe tomar como "no está en vivo".
 */
export async function enVivo(env, canales, ahora = Math.floor(Date.now() / 1000)) {
  if (!canales.length) return new Map();
  if (!env.TWITCH_ID || !env.TWITCH_SECRET) throw new Error("Falta configurar Twitch");
  const consulta = new URLSearchParams(canales.slice(0, 100).map((c) => ["user_login", c.toLowerCase()]));
  for (let intento = 0; ; intento++) {
    const r = await fetch("https://api.twitch.tv/helix/streams?first=100&" + consulta, {
      headers: { "Client-Id": env.TWITCH_ID, Authorization: "Bearer " + (await pedirToken(env, ahora)) },
    });
    if (r.status === 401 && intento === 0) {
      token = null; // Twitch lo anuló antes de tiempo
      continue;
    }
    if (!r.ok) throw new Error("Twitch respondió " + r.status);
    const { data } = await r.json();
    return new Map(data.filter((s) => s.type === "live").map((s) => [s.user_login.toLowerCase(), { id: s.id }]));
  }
}

/** Solo para las pruebas. */
export const olvidarToken = () => (token = null);
