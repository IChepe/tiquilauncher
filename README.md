<p align="center"><img src="design/icon.png" width="128" alt="TiquiLauncher"></p>

<h1 align="center">🇨🇷 TiquiLauncher</h1>

<p align="center">
<b>Launcher de Minecraft: Java Edition 100 % open source, ligero y hecho en Costa Rica.</b><br>
<b>A 100% open-source, lightweight Minecraft: Java Edition launcher made in Costa Rica.</b>
</p>

<p align="center"><img src="static/banners/bosque.webp" alt="Banner Monteverde"></p>

<p align="center">
⬇️ <a href="https://github.com/IChepe/tiquilauncher/releases/latest"><b>Descargar para Windows y Linux / Download for Windows and Linux</b></a><br>
🍽️ <a href="https://paypal.me/JAstorgaMora"><b>Invita a comer al creador / Buy the creator a meal</b></a>
</p>

[Español](#español) · [English](#english)

---

## Español

TiquiLauncher es un launcher de Minecraft: Java Edition **100 % de código abierto**, con una interfaz moderna inspirada en Costa Rica ("Tiquicia") e integración directa con **Modrinth** para descargar mods, modpacks, resource packs, shaders y data packs con un clic.

### 🔒 Solo cuentas premium

TiquiLauncher **solo permite jugar con cuentas legítimas**. Puedes abrir el launcher, crear instancias e instalar mods sin iniciar sesión, pero **para jugar es obligatorio iniciar sesión con una cuenta de Microsoft que tenga Minecraft: Java Edition comprado** (o Game Pass). **No existe modo sin cuenta ("offline")**, ni siquiera en desarrollo, porque este proyecto **no promueve la piratería**.

- Inicio de sesión oficial de Microsoft (código de dispositivo): nunca vemos tu contraseña.
- Se verifica que la cuenta tenga el juego antes de dejarte jugar.
- La sesión se guarda cifrada en el almacén seguro del sistema (Administrador de credenciales de Windows).

### ✨ Funciones

| | |
|---|---|
| 🎮 **Jugar** | Descarga y verifica (SHA1) el juego, librerías, recursos y el Java correcto de los servidores oficiales de Mojang. |
| 🧩 **Motores de mods** | **Fabric**, **Quilt**, **NeoForge** y **Forge**. |
| 🔎 **Modrinth y CurseForge** | Busca e instala mods (con sus dependencias), modpacks (`.mrpack`), resource packs, shaders y data packs. Solo muestra lo compatible con tu instancia. |
| 📦 **Instancias** | Cada instancia tiene sus propios mundos, mods y ajustes. Activa, desactiva o borra mods. |
| 👕 **Skins y capas** | Vista 3D de tu skin, sube skins nuevas (clásica o delgada), cambia de capa y guarda tus skins en una biblioteca. |
| 🪽 **Alas** | 122 alas animadas a juego con las capas de TiquiLauncher, que se ven en el juego junto con tu capa. |
| 🎩 **Sombreros** | 50 sombreros navideños en 3D. Se ven en TiquiClient y en tus instancias normales de Fabric, Quilt, Forge y NeoForge. |
| 🐾 **Mascotas** | 150 mascotas animadas que van en tu hombro: mobs, animales del mundo y fauna de Costa Rica. Con 7 colores, 14 accesorios, hombro y tamaño a tu gusto. Se ven en TiquiClient y en Fabric, Quilt, Forge y NeoForge. |
| 🌎 **Español e inglés** | El launcher sale en el idioma de tu sistema y lo puedes cambiar en Ajustes → Idioma. |
| 🌎 **Países** | 21 países de Latinoamérica con más de 700 capas, alas, sombreros y mascotas propias. |
| 🎨 **25 temas** | Bosque Nuboso, Carreta de Sarchí, Tricolor (modo claro) y Arenal al atardecer, con banners en pixel art, y uno por cada país de la International Update. |
| ⚡ **Ligero** | Hecho con Tauri 2 (Rust) + Svelte 5: el ejecutable pesa pocos MB y usa ~40 MB de RAM. |

### 🗺️ Hoja de ruta

- [x] Lanzar Minecraft vanilla
- [x] Inicio de sesión con Microsoft y verificación de compra
- [x] Fabric, Quilt, NeoForge y Forge
- [x] Modrinth: mods, modpacks, resource packs, shaders y data packs
- [x] Skins y capas
- [x] CurseForge (la API key se protege con un servidor intermediario: [docs/CURSEFORGE.md](docs/CURSEFORGE.md))
- [x] Actualizaciones automáticas del launcher

### 🛠️ Compilar

Requisitos: [Node.js](https://nodejs.org) 20+, [Rust](https://rustup.rs) y, en Windows, Visual Studio Build Tools con "Desarrollo de escritorio con C++".

En Linux (Debian/Ubuntu) instala antes las librerías del sistema:

```bash
sudo apt install libwebkit2gtk-4.1-dev libappindicator3-dev librsvg2-dev patchelf libdbus-1-dev libssl-dev
```

```bash
npm install
npm run tauri dev     # modo desarrollo
npm run tauri build   # instalador en src-tauri/target/release/bundle
```

### 🐧 Linux

Cada versión trae un **AppImage** (se actualiza solo), un **.deb** (Debian, Ubuntu, Mint…) y un **.rpm** (Fedora, openSUSE…). Los compila GitHub Actions ([.github/workflows/linux.yml](.github/workflows/linux.yml)).

- AppImage: `chmod +x TiquiLauncher_*.AppImage` y ábrelo.
- La sesión se guarda en el llavero del sistema (GNOME Keyring, KWallet…). Si tu escritorio no tiene uno, instala `gnome-keyring`.
- Los datos del launcher quedan en `~/.local/share/com.tiquilauncher.app`.

> En Windows, si la carpeta del proyecto tiene una ruta muy larga, el enlazador puede fallar (LNK1104). Muévela a una ruta corta (por ejemplo `C:\dev\tiquilauncher`) o define `CARGO_TARGET_DIR` con una ruta corta.

El inicio de sesión usa una app registrada en Azure. Si haces un fork, registra tu propia app y sigue [docs/AZURE.md](docs/AZURE.md).

---

## English

TiquiLauncher is a **100% open-source** Minecraft: Java Edition launcher with a modern, Costa Rica–inspired interface ("Tiquicia" is a nickname for Costa Rica) and built-in **Modrinth** integration to install mods, modpacks, resource packs, shaders and data packs in one click.

### 🔒 Premium accounts only

TiquiLauncher **only allows playing with legitimate accounts**. You can open the launcher, create instances and install mods without signing in, but **playing requires signing in with a Microsoft account that owns Minecraft: Java Edition** (or Game Pass). **There is no offline mode**, not even in development builds, because this project **does not support piracy**.

- Official Microsoft sign-in (device code flow): we never see your password.
- Game ownership is verified before you can play.
- Your session is stored encrypted in the operating system's secure credential store.

### ✨ Features

| | |
|---|---|
| 🎮 **Play** | Downloads and verifies (SHA1) the game, libraries, assets and the right Java runtime from Mojang's official servers. |
| 🧩 **Mod loaders** | **Fabric**, **Quilt**, **NeoForge** and **Forge**. |
| 🔎 **Modrinth & CurseForge** | Search and install mods (with their dependencies), modpacks (`.mrpack`), resource packs, shaders and data packs. Only shows what is compatible with your instance. |
| 📦 **Instances** | Each instance has its own worlds, mods and settings. Enable, disable or delete mods. |
| 👕 **Skins & capes** | 3D skin preview, upload new skins (classic or slim), switch capes and keep a skin library. |
| 🪽 **Wings** | 122 animated wings matching the TiquiLauncher capes, shown in game next to your cape. |
| 🎩 **Hats** | 50 Christmas hats in 3D. They show in TiquiClient and in your regular Fabric, Quilt, Forge and NeoForge instances. |
| 🌎 **Spanish and English** | The launcher follows your system language, and you can change it in Settings → Language. |
| 🌎 **Countries** | 21 Latin American countries with over 700 capes, wings, hats and pets of their own. |
| 🎨 **25 themes** | Cloud Forest, Sarchí Oxcart, Tricolor (light mode) and Arenal at Sunset, with pixel-art banners, plus one for each country in the International Update. |
| ⚡ **Lightweight** | Built with Tauri 2 (Rust) + Svelte 5: a few MB on disk and ~40 MB of RAM. |

### 🗺️ Roadmap

- [x] Launch vanilla Minecraft
- [x] Microsoft sign-in and ownership check
- [x] Fabric, Quilt, NeoForge and Forge
- [x] Modrinth: mods, modpacks, resource packs, shaders and data packs
- [x] Skins and capes
- [x] CurseForge (the API key is kept on a proxy server: [docs/CURSEFORGE.md](docs/CURSEFORGE.md))
- [x] Launcher auto-updates

### 🛠️ Build

Requirements: [Node.js](https://nodejs.org) 20+, [Rust](https://rustup.rs) and, on Windows, Visual Studio Build Tools with "Desktop development with C++".

On Linux (Debian/Ubuntu), install the system libraries first:

```bash
sudo apt install libwebkit2gtk-4.1-dev libappindicator3-dev librsvg2-dev patchelf libdbus-1-dev libssl-dev
```

```bash
npm install
npm run tauri dev     # development
npm run tauri build   # installer in src-tauri/target/release/bundle
```

### 🐧 Linux

Every release ships an **AppImage** (updates itself), a **.deb** (Debian, Ubuntu, Mint…) and an **.rpm** (Fedora, openSUSE…). They're built by GitHub Actions ([.github/workflows/linux.yml](.github/workflows/linux.yml)).

- AppImage: `chmod +x TiquiLauncher_*.AppImage` and open it.
- Your session is stored in the system keyring (GNOME Keyring, KWallet…). If your desktop doesn't have one, install `gnome-keyring`.
- Launcher data lives in `~/.local/share/com.tiquilauncher.app`.

Sign-in uses an app registered in Azure. If you fork the project, register your own app and follow [docs/AZURE.md](docs/AZURE.md).

---

## 📁 Estructura / Structure

```
src/                       Interfaz / UI (Svelte 5)
src-tauri/src/
  auth.rs                  Microsoft → Xbox → Minecraft (premium)
  launch.rs                Prepara y lanza el juego / prepares and launches the game
  loader.rs                Fabric, Quilt, NeoForge y Forge
  modrinth.rs              Mods, modpacks, resource packs, shaders, data packs
  skins.rs                 Skins y capas / skins and capes
  java.rs                  Java automático / automatic Java runtime
  download.rs              Descargas en paralelo con SHA1 / parallel SHA1-verified downloads
```

## 🍽️ Apoya el proyecto / Support the project

TiquiLauncher es gratis y de código abierto, y lo seguirá siendo. Si te gusta y quieres que siga creciendo, puedes **invitar a comer al creador** con una donación por PayPal. ¡Pura vida!

TiquiLauncher is free and open source, and it will stay that way. If you enjoy it and want it to keep growing, you can **buy the creator a meal** with a PayPal donation.

👉 **[paypal.me/JAstorgaMora](https://paypal.me/JAstorgaMora)**

## 📄 Licencia / License

[MIT](LICENSE)

---

**NO ES UN PRODUCTO OFICIAL DE MINECRAFT. NO ESTÁ APROBADO POR MOJANG NI MICROSOFT, NI ASOCIADO CON ELLOS.**
**NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.**
