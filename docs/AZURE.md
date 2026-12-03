# Inicio de sesión con Microsoft (Azure + Mojang)

TiquiLauncher es **premium**: para jugar hay que iniciar sesión con una cuenta de
Microsoft que tenga Minecraft: Java Edition. Para eso el launcher usa una app
registrada en Azure. Su *Client ID* está en `src-tauri/src/auth.rs`
(`DEFAULT_CLIENT_ID`) y se puede cambiar al compilar con la variable de entorno
`TIQUI_MS_CLIENT_ID`. El Client ID **no es secreto**: no hay contraseña de app.

## 1. Registrar la app (ya hecho)

portal.azure.com → **Registros de aplicaciones** → **Nuevo registro**.

## 2. Tipos de cuenta

En **Información general → Tipos de cuenta admitidos** debe incluir
**cuentas personales de Microsoft** (por ejemplo, "Cuentas en cualquier directorio
organizativo y cuentas personales de Microsoft" o "Solo cuentas personales").

Error si falta: *"La app de Azure no acepta cuentas personales de Microsoft"*.

## 3. Permitir flujos de cliente público

TiquiLauncher usa el **flujo de código de dispositivo** (el usuario abre
microsoft.com/link y escribe un código). Azure solo lo permite si:

**Autenticación → Configuración avanzada → Permitir flujos de clientes públicos = Sí → Guardar.**

Error si falta: *"La app de Azure no tiene activado Permitir flujos de cliente público"*.

## 4. Pedir acceso a Mojang

Las apps nuevas no pueden usar la API de Minecraft hasta que Mojang las aprueba.
Llena el formulario de revisión: <https://aka.ms/mce-reviewappid>
(pide el Client ID y una descripción del launcher). La aprobación puede tardar días.

Error mientras no esté aprobada: *"Mojang todavía no aprobó esta app para usar la API de Minecraft"*.

## Mientras esperas la aprobación

Puedes abrir el launcher, crear instancias e instalar mods y modpacks sin cuenta.
Lo único que no se puede hacer es **jugar** (y cambiar la skin): TiquiLauncher no
tiene modo sin cuenta, ni siquiera en desarrollo, para no promover la piratería.

## Cómo funciona por dentro

1. Microsoft (código de dispositivo) → token de Microsoft + refresh token
2. Xbox Live → token de Xbox
3. XSTS → token XSTS
4. `api.minecraftservices.com/authentication/login_with_xbox` → token de Minecraft
5. `/minecraft/profile` → nombre, UUID, skins. **Si no existe, la cuenta no tiene el juego** y no se puede jugar.

Solo se guarda el refresh token, en el almacén seguro del sistema
(Administrador de credenciales de Windows). Cerrar sesión lo borra.
