# CurseForge

TiquiLauncher puede buscar e instalar mods, modpacks, resource packs, shaders y
data packs de **CurseForge**, además de Modrinth. CurseForge exige una **API key**.

## 1. Pedir la API key

1. Entra a <https://console.curseforge.com> e inicia sesión (o crea una cuenta).
2. Llena el formulario de solicitud de API key: nombre del proyecto
   (TiquiLauncher), descripción y el enlace del repositorio de GitHub.
3. Espera la aprobación por correo (puede tardar unos días).
4. Cuando la aprueben, copia la key desde la consola (sección **API keys**).

## 2. Ponerla en el proyecto (sin subirla a GitHub)

CurseForge **prohíbe publicar la API key**. Por eso no está en el repositorio:

1. Crea el archivo `src-tauri/curseforge.key`.
2. Pega la key adentro (una sola línea) y guarda.

Ese archivo está en `.gitignore`, así que git nunca lo sube. Al compilar
(`npm run tauri dev` o `npm run tauri build`) la key se mete dentro del ejecutable.

También se puede pasar con la variable de entorno `TIQUI_CF_API_KEY`
(útil en GitHub Actions usando un *secret*).

Si se compila sin key, la pestaña **CurseForge** de Explorar muestra un aviso y
todo lo demás funciona igual con Modrinth.

## Limitaciones

- Algunos autores de CurseForge **no permiten** descargar sus archivos desde
  launchers. TiquiLauncher lo avisa y muestra el enlace para descargarlos a mano.
- Los modpacks de **Forge/NeoForge** todavía no son compatibles (solo Fabric y Quilt).
