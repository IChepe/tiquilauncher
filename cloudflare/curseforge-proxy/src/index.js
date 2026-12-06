// Intermediario entre TiquiLauncher y la API de CurseForge.
//
// La API key de CurseForge vive SOLO aquí, como secreto de Cloudflare (CF_API_KEY).
// No está en el instalador ni en GitHub. Este servidor solo deja pasar las consultas
// que usa el launcher, y solo de Minecraft, para que no sirva para nada más.

const API = "https://api.curseforge.com";
const MINECRAFT = "432";

const ROUTES = [
  { method: "GET", path: /^\/v1\/mods\/search$/ },
  { method: "GET", path: /^\/v1\/mods\/\d{1,10}$/ },
  { method: "GET", path: /^\/v1\/mods\/\d{1,10}\/files$/ },
  { method: "POST", path: /^\/v1\/mods\/files$/, list: "fileIds" },
  { method: "POST", path: /^\/v1\/mods$/, list: "modIds" },
];

const json = (data, status = 200) =>
  new Response(JSON.stringify(data), { status, headers: { "Content-Type": "application/json" } });

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);
    if (url.pathname === "/") return new Response("TiquiLauncher · CurseForge 🐸");

    const route = ROUTES.find((r) => r.method === request.method && r.path.test(url.pathname));
    if (!route) return json({ error: "Ruta no permitida" }, 404);
    if (!env.CF_API_KEY) return json({ error: "Falta configurar la API key" }, 500);

    const headers = { "x-api-key": env.CF_API_KEY, Accept: "application/json" };

    if (request.method === "GET") {
      if (url.pathname === "/v1/mods/search" && url.searchParams.get("gameId") !== MINECRAFT) {
        return json({ error: "Solo Minecraft" }, 400);
      }
      // Caché de 5 minutos: las búsquedas repetidas no gastan consultas de CurseForge.
      const cache = caches.default;
      const cacheKey = new Request(url.toString(), { method: "GET" });
      const cached = await cache.match(cacheKey);
      if (cached) return cached;

      const upstream = await fetch(API + url.pathname + url.search, { headers });
      const res = new Response(upstream.body, upstream);
      res.headers.set("Cache-Control", "public, max-age=300");
      if (upstream.ok) ctx.waitUntil(cache.put(cacheKey, res.clone()));
      return res;
    }

    // POST: solo listas de números (ids de mods o de archivos).
    const text = await request.text();
    if (text.length > 20000) return json({ error: "Solicitud demasiado grande" }, 413);
    let body;
    try {
      body = JSON.parse(text);
    } catch {
      return json({ error: "JSON inválido" }, 400);
    }
    const ids = body?.[route.list];
    if (!Array.isArray(ids) || ids.length === 0 || ids.length > 1000 || !ids.every((n) => Number.isInteger(n) && n > 0)) {
      return json({ error: "Lista de ids inválida" }, 400);
    }
    const upstream = await fetch(API + url.pathname, {
      method: "POST",
      headers: { ...headers, "Content-Type": "application/json" },
      body: JSON.stringify({ [route.list]: ids }),
    });
    return new Response(upstream.body, {
      status: upstream.status,
      headers: { "Content-Type": "application/json" },
    });
  },
};
