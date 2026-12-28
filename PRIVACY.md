# Política de privacidad / Privacy policy

[Español](#español) · [English](#english)

---

## Español

TiquiLauncher **no tiene telemetría, analíticas ni publicidad** y no vende ni comparte datos. El launcher solo se conecta a otros servicios cuando lo necesita para algo que tú pediste, como iniciar sesión, jugar o buscar un mod. Esta página explica a cuáles y qué se envía.

### Qué se guarda en tu computadora

- **Tu sesión de Microsoft** se guarda cifrada en el almacén seguro del sistema (Administrador de credenciales de Windows o el llavero de Linux). Nunca vemos ni guardamos tu contraseña: el inicio de sesión se hace en la página oficial de Microsoft.
- **Tus instancias, mods, mundos y ajustes** se guardan en la carpeta de datos del launcher, en tu computadora.

### A qué servicios se conecta y para qué

| Servicio | Para qué | Qué se envía |
|---|---|---|
| **Microsoft, Xbox Live y Mojang** | Iniciar sesión, comprobar que tienes el juego, jugar y cambiar tu skin | Los datos de inicio de sesión de Microsoft, solo a Microsoft y Mojang. El token de tu cuenta **solo** va a Mojang y Microsoft. |
| **Mojang** (piston-meta, libraries, resources) | Descargar el juego, sus librerías, sonidos y texturas | Solo las descargas |
| **Fabric, Quilt, Forge y NeoForge** | Descargar el cargador de mods que elegiste | Solo las descargas |
| **Modrinth** | Buscar e instalar mods, modpacks, resource packs y shaders; reconocer mods al exportar un modpack | Lo que buscas y, al exportar, los hashes SHA-1 de los archivos |
| **Servidor de CurseForge de TiquiLauncher** (Cloudflare) | Buscar e instalar contenido de CurseForge | Lo que buscas. El servidor solo reenvía la consulta a CurseForge con la API key del proyecto |
| **Servidor de capas de TiquiLauncher** (Cloudflare) | Mostrar y cambiar las capas, alas, sombreros y mascotas de TiquiLauncher, y reclamar cosméticos exclusivos | Tu UUID de Minecraft y lo que elegiste o reclamaste, firmado con el certificado de jugador que Mojang le da a tu cuenta. En el juego, los mods TiquiCapes y TiquiClient piden los cosméticos de los jugadores que ves, usando su UUID |
| **NameMC** | Solo si abres la ventana de NameMC: se muestra el sitio tal cual, como en un navegador | Lo que el propio sitio de NameMC recibe al navegarlo |
| **GitHub** | Buscar actualizaciones del launcher y descargarlas | Solo la consulta de la versión más reciente |

Además, como todo sitio web, estos servicios reciben tu dirección IP al conectarte. Cada uno tiene su propia política de privacidad: [Microsoft](https://privacy.microsoft.com/), [Modrinth](https://modrinth.com/legal/privacy), [CurseForge / Overwolf](https://www.overwolf.com/legal/privacy/), [Cloudflare](https://www.cloudflare.com/privacypolicy/), [NameMC](https://namemc.com/privacy-policy) y [GitHub](https://docs.github.com/site-policy/privacy-policies/github-general-privacy-statement).

### Servidores de TiquiLauncher

El servidor de capas guarda el **UUID de Minecraft** de cada jugador junto con la capa, las alas, el sombrero y la mascota que eligió, los cosméticos exclusivos que reclamó, y las fechas. No guarda tu correo ni tu dirección IP. Si te quitas un cosmético desde el launcher, ese registro se borra. Los exclusivos que reclamaste se guardan para que los conserves; si quieres borrarlos, pídelo en el contacto de abajo. Qué cosméticos usa o reclamó un UUID es información pública: así los demás los ven en el juego. El servidor de CurseForge no guarda nada.

**Solo si eres del staff o partner:** nuestro bot de Discord guarda tu ID de Discord. Del staff también guarda el nick y el UUID de Minecraft que escribes en `/staff`; el nick se consulta en Mojang o en [PlayerDB](https://playerdb.co/) para encontrar la cuenta, y se borra cuando dejas el staff. También guarda las tareas que tomas, las evidencias que registras y sus reseñas; si quieres borrarlas, pídelo en el contacto de abajo. De los partners se consulta en Twitch si su canal está en vivo.

### Contacto

Si tienes dudas sobre privacidad, abre un issue en https://github.com/IChepe/tiquilauncher/issues.

---

## English

TiquiLauncher **has no telemetry, analytics or ads** and does not sell or share data. The launcher only connects to other services when it needs to for something you asked for, such as signing in, playing or searching for a mod. This page explains which services and what is sent.

### What is stored on your computer

- **Your Microsoft session** is stored encrypted in the system's secure storage (Windows Credential Manager or the Linux keyring). We never see or store your password: you sign in on Microsoft's official page.
- **Your instances, mods, worlds and settings** are stored in the launcher's data folder, on your computer.

### Which services it connects to, and why

| Service | Why | What is sent |
|---|---|---|
| **Microsoft, Xbox Live and Mojang** | Sign in, check that you own the game, play and change your skin | Your Microsoft sign-in data, only to Microsoft and Mojang. Your account token **only** goes to Mojang and Microsoft. |
| **Mojang** (piston-meta, libraries, resources) | Download the game, its libraries, sounds and textures | Downloads only |
| **Fabric, Quilt, Forge and NeoForge** | Download the mod loader you picked | Downloads only |
| **Modrinth** | Search and install mods, modpacks, resource packs and shaders; recognize mods when exporting a modpack | What you search for and, when exporting, the SHA-1 hashes of the files |
| **TiquiLauncher's CurseForge server** (Cloudflare) | Search and install CurseForge content | What you search for. The server only forwards the request to CurseForge with the project's API key |
| **TiquiLauncher's cape server** (Cloudflare) | Show and change TiquiLauncher capes, wings, hats and pets, and claim exclusive cosmetics | Your Minecraft UUID and what you picked or claimed, signed with the player certificate Mojang gives your account. In game, the TiquiCapes and TiquiClient mods ask for the cosmetics of the players you see, using their UUID |
| **NameMC** | Only if you open the NameMC window: the site is shown as is, like in a browser | Whatever the NameMC site itself receives when you browse it |
| **GitHub** | Check for launcher updates and download them | Only the request for the latest version |

Like any website, these services also receive your IP address when you connect. Each has its own privacy policy: [Microsoft](https://privacy.microsoft.com/), [Modrinth](https://modrinth.com/legal/privacy), [CurseForge / Overwolf](https://www.overwolf.com/legal/privacy/), [Cloudflare](https://www.cloudflare.com/privacypolicy/), [NameMC](https://namemc.com/privacy-policy) and [GitHub](https://docs.github.com/site-policy/privacy-policies/github-general-privacy-statement).

### TiquiLauncher's servers

The cape server stores each player's **Minecraft UUID** with the cape, wings, hat and pet they picked, the exclusive cosmetics they claimed, and the dates. It does not store your email or IP address. If you take off a cosmetic from the launcher, that record is deleted. Exclusives you claimed are kept so you don't lose them; to have them deleted, ask through the contact below. Which cosmetics a UUID uses or has claimed is public information: that's how others see them in game. The CurseForge server stores nothing.

**Only if you are staff or a partner:** our Discord bot stores your Discord ID. For staff it also stores the Minecraft name and UUID you enter in `/staff`; the name is looked up at Mojang or [PlayerDB](https://playerdb.co/) to find the account, and it is deleted when you leave the staff. It also stores the tasks you take, the work you register and its reviews; to have them deleted, ask through the contact below. For partners, we ask Twitch whether their channel is live.

### Contact

For privacy questions, open an issue at https://github.com/IChepe/tiquilauncher/issues.
