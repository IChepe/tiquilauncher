# CurseForge

TiquiLauncher busca e instala mods, modpacks, resource packs, shaders y data packs
de **CurseForge**, además de Modrinth.

## Cómo se protege la API key

La API de CurseForge exige una **API key**, y CurseForge no permite publicarla.
Como TiquiLauncher es de código abierto, la key **no va en el launcher**:

```
TiquiLauncher  →  servidor intermediario (Cloudflare Worker)  →  api.curseforge.com
                  guarda la key como secreto
```

- El código del servidor está en [`cloudflare/curseforge-proxy`](../cloudflare/curseforge-proxy).
- La key vive solo en Cloudflare, como el secreto `CF_API_KEY`.
- El servidor solo deja pasar las consultas que usa el launcher, y solo de Minecraft.
  Además guarda las búsquedas 5 minutos en caché para gastar menos consultas.
- El launcher usa la dirección que está en `DEFAULT_PROXY`
  (`src-tauri/src/curseforge.rs`). Se puede cambiar al compilar con `TIQUI_CF_PROXY`.

## Publicar o actualizar el servidor

Requisitos: una cuenta gratis de Cloudflare y una API key de
[console.curseforge.com](https://console.curseforge.com).

```powershell
cd cloudflare\curseforge-proxy
npx.cmd wrangler@4 login                          # autorizar con tu cuenta de Cloudflare
npx.cmd wrangler@4 deploy                         # publicar el servidor
npx.cmd wrangler@4 secret put CF_API_KEY          # pegar la API key cuando la pida
```

> En Windows, si la carpeta del proyecto tiene una ruta muy larga, `wrangler`
> puede fallar con `ENAMETOOLONG`: copia la carpeta a una ruta corta y corre los
> comandos desde ahí.

Si haces un fork de TiquiLauncher, publica tu propio servidor con tu propia key y
cambia `DEFAULT_PROXY`.

## Probar con la key directa (solo en tu PC)

Para depurar se puede compilar con la key directa: crea `src-tauri/curseforge.key`
(ignorado por git) o define `TIQUI_CF_API_KEY`. **Nunca publiques un instalador
compilado así**: la key quedaría dentro del ejecutable.

## Limitaciones

- Algunos autores de CurseForge **no permiten** descargar sus archivos desde
  launchers. TiquiLauncher lo avisa y muestra el enlace para descargarlos a mano.
- Los modpacks de **Forge/NeoForge** todavía no son compatibles: el launcher solo
  muestra e instala los de Fabric y Quilt.
