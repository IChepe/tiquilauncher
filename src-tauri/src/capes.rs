//! Capas de TiquiLauncher.
//!
//! - El catálogo y la capa de cada jugador viven en el servidor `cloudflare/capes`.
//! - Para cambiar la capa se demuestra la identidad con el certificado de jugador de Mojang
//!   (ver `set`): el token de la cuenta solo va a Mojang.
//! - Cada capa tiene `<id>.hd.png` (textura de 64·s × 32·s) y, si es animada, `<id>.anim.png`
//!   (la cara de afuera de cada fotograma, 10s × 16s, una debajo de otra).
//! - En el juego, capas, alas y sombreros los dibuja el mod TiquiCapes (`mod/tiquicapes`), que el
//!   launcher copia a las instancias con mods (Fabric, Quilt, NeoForge y Forge) de las versiones
//!   soportadas. Las instancias de TiquiClient no lo llevan: ese cliente ya los trae.

use anyhow::{bail, Context, Result};
use serde::{Deserialize, Serialize};
use serde_json::{json, Value};
use std::path::Path;
use std::sync::OnceLock;
use tokio::sync::Mutex;

use crate::auth;
use crate::download::http;
use crate::instances::Instance;

const API: &str = "https://tiquilauncher-capes.tiquilauncher.workers.dev";
/// URL del servidor. En desarrollo se puede usar uno local: TIQUI_CAPES_API=http://127.0.0.1:8787
fn url(path: &str) -> String {
    #[cfg(debug_assertions)]
    if let Ok(base) = std::env::var("TIQUI_CAPES_API") {
        return format!("{base}{path}");
    }
    format!("{API}{path}")
}
const MOD_FILE: &str = "tiquicapes.jar";

/// Jars del mod incluidos en el launcher: versión de Minecraft, motores y archivo.
/// Los arma `gradlew empaquetar` (ver mod/tiquicapes/versiones.json).
const FABRIC: &[&str] = &["fabric", "quilt"];
const FORGE: &[&str] = &["forge", "neoforge"];
const TODOS: &[&str] = &["fabric", "quilt", "forge", "neoforge"];
type ModJar = (&'static str, &'static [&'static str], &'static [u8]);
const MOD_JARS: &[ModJar] = &[
    ("26.4", TODOS, include_bytes!("../mods/tiquicapes-26.4.1-todos.jar")),
    ("26.3", TODOS, include_bytes!("../mods/tiquicapes-26.3-todos.jar")),
    ("26.2", TODOS, include_bytes!("../mods/tiquicapes-26.2-todos.jar")),
    ("26.1", TODOS, include_bytes!("../mods/tiquicapes-26.1.2-todos.jar")),
    ("1.21.11", FABRIC, include_bytes!("../mods/tiquicapes-1.21.11-fabric.jar")),
    ("1.21.11", FORGE, include_bytes!("../mods/tiquicapes-1.21.11-mojmap.jar")),
    ("1.21.10", FABRIC, include_bytes!("../mods/tiquicapes-1.21.10-fabric.jar")),
    ("1.21.10", FORGE, include_bytes!("../mods/tiquicapes-1.21.10-mojmap.jar")),
    ("1.21.8", FABRIC, include_bytes!("../mods/tiquicapes-1.21.8-fabric.jar")),
    ("1.21.8", FORGE, include_bytes!("../mods/tiquicapes-1.21.8-mojmap.jar")),
    ("1.21.5", FABRIC, include_bytes!("../mods/tiquicapes-1.21.5-fabric.jar")),
    ("1.21.5", FORGE, include_bytes!("../mods/tiquicapes-1.21.5-mojmap.jar")),
    ("1.21.4", FABRIC, include_bytes!("../mods/tiquicapes-1.21.4-fabric.jar")),
    ("1.21.4", FORGE, include_bytes!("../mods/tiquicapes-1.21.4-mojmap.jar")),
    ("1.21.1", FABRIC, include_bytes!("../mods/tiquicapes-1.21.1-fabric.jar")),
    ("1.21.1", FORGE, include_bytes!("../mods/tiquicapes-1.21.1-mojmap.jar")),
    ("1.20.4", FABRIC, include_bytes!("../mods/tiquicapes-1.20.4-fabric.jar")),
    ("1.20.4", &["forge"], include_bytes!("../mods/tiquicapes-1.20.4-srg.jar")),
    ("1.20.4", &["neoforge"], include_bytes!("../mods/tiquicapes-1.20.4-mojmap.jar")),
    ("1.20.1", FABRIC, include_bytes!("../mods/tiquicapes-1.20.1-fabric.jar")),
    ("1.20.1", FORGE, include_bytes!("../mods/tiquicapes-1.20.1-srg.jar")),
    ("1.19.4", FABRIC, include_bytes!("../mods/tiquicapes-1.19.4-fabric.jar")),
    ("1.19.4", FORGE, include_bytes!("../mods/tiquicapes-1.19.4-srg.jar")),
    ("1.19.2", FABRIC, include_bytes!("../mods/tiquicapes-1.19.2-fabric.jar")),
    ("1.19.2", FORGE, include_bytes!("../mods/tiquicapes-1.19.2-srg.jar")),
    ("1.18.2", FABRIC, include_bytes!("../mods/tiquicapes-1.18.2-fabric.jar")),
    ("1.18.2", FORGE, include_bytes!("../mods/tiquicapes-1.18.2-srg.jar")),
    ("1.16.5", FABRIC, include_bytes!("../mods/tiquicapes-1.16.5-fabric.jar")),
    ("1.16.5", FORGE, include_bytes!("../mods/tiquicapes-1.16.5-srg.jar")),
    ("1.8.9", FABRIC, include_bytes!("../mods/tiquicapes-1.8.9-fabric.jar")),
];

fn one() -> u32 {
    1
}
fn hundred() -> u32 {
    100
}

#[derive(Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct Cape {
    pub id: String,
    pub name: String,
    #[serde(default)]
    pub name_en: String,
    #[serde(default)]
    pub collection: String,
    #[serde(default)]
    pub series: String,
    /// La textura mide 64·scale × 32·scale.
    #[serde(default = "one")]
    pub scale: u32,
    /// 1 = capa fija.
    #[serde(default = "one")]
    pub frames: u32,
    #[serde(default = "hundred")]
    pub frame_ms: u32,
    /// Textura completa (primer fotograma) como data URL.
    #[serde(default)]
    pub data_url: String,
}

fn cache() -> &'static Mutex<Option<Vec<Cape>>> {
    static C: OnceLock<Mutex<Option<Vec<Cape>>>> = OnceLock::new();
    C.get_or_init(|| Mutex::new(None))
}

async fn image(path: &str) -> Result<String> {
    let bytes = http().get(url(&format!("/v1/capes/{path}"))).send().await?.error_for_status()?.bytes().await?;
    Ok(crate::skins::data_url(&bytes))
}

fn valid_id(id: &str) -> bool {
    !id.is_empty() && id.len() <= 32 && id.bytes().all(|c| c.is_ascii_lowercase() || c.is_ascii_digit() || c == b'_')
}

/// Catálogo con las imágenes como data URL (así la vista 3D no depende de CORS).
pub async fn catalog() -> Result<Vec<Cape>> {
    let mut guard = cache().lock().await;
    if let Some(c) = guard.as_ref() {
        return Ok(c.clone());
    }
    let list: Vec<Cape> = http()
        .get(url("/v1/capes"))
        .send()
        .await?
        .error_for_status()
        .context(crate::i18n::t("No se pudo cargar el catálogo de capas", "Couldn't load the cape catalog"))?
        .json()
        .await?;
    use futures::stream::{self, StreamExt, TryStreamExt};
    let out: Vec<Cape> = stream::iter(list.into_iter().filter(|c| valid_id(&c.id) && (1..=16).contains(&c.scale)))
        .map(|mut c| async move {
            c.data_url = image(&format!("{}.hd.png", c.id)).await?;
            anyhow::Ok(c)
        })
        .buffered(12)
        .try_collect()
        .await
        .context(crate::i18n::t("No se pudieron cargar las imágenes de las capas", "Couldn't load the cape images"))?;
    *guard = Some(out.clone());
    Ok(out)
}

/// Fotogramas de una capa animada (data URL), para la vista 3D.
pub async fn frames(id: &str) -> Result<String> {
    static C: OnceLock<Mutex<std::collections::HashMap<String, String>>> = OnceLock::new();
    if !valid_id(id) {
        bail!(crate::i18n::t("Capa inválida", "Invalid cape"));
    }
    let mut cache = C.get_or_init(Default::default).lock().await;
    if let Some(u) = cache.get(id) {
        return Ok(u.clone());
    }
    let url = image(&format!("{id}.anim.png")).await?;
    cache.insert(id.to_string(), url.clone());
    Ok(url)
}

/// Capa de TiquiLauncher que tiene puesta la cuenta (o None).
pub async fn current(uuid: &str) -> Result<Option<String>> {
    let uuid = uuid.replace('-', "");
    let v: Value = http().get(url(&format!("/v1/players/{uuid}"))).send().await?.error_for_status()?.json().await?;
    Ok(v["cape"].as_str().filter(|c| valid_id(c)).map(str::to_string))
}

/// Quita las líneas "-----BEGIN ...-----" de un PEM y decodifica el base64.
fn pem_der(pem: &str) -> Result<Vec<u8>> {
    use base64::Engine;
    let body: String = pem.lines().filter(|l| !l.starts_with("-----")).collect::<Vec<_>>().join("");
    Ok(base64::engine::general_purpose::STANDARD.decode(body.trim())?)
}

fn private_key(pem: &str) -> Result<rsa::RsaPrivateKey> {
    use rsa::pkcs1::DecodeRsaPrivateKey;
    use rsa::pkcs8::DecodePrivateKey;
    let der = pem_der(pem)?;
    // Mojang dice "RSA PRIVATE KEY" pero manda PKCS#8; se aceptan los dos formatos.
    rsa::RsaPrivateKey::from_pkcs8_der(&der)
        .or_else(|_| rsa::RsaPrivateKey::from_pkcs1_der(&der))
        .context(crate::i18n::t("Llave del certificado inválida", "Invalid certificate key"))
}

/// Mensaje que se firma (debe coincidir con cloudflare/capes/src/index.js).
fn message(uuid: &str, ts: i64, cape: Option<&str>) -> String {
    format!("tiquicapes:{uuid}:{ts}:{}", cape.unwrap_or(""))
}

/// Cambia la capa de la cuenta con sesión iniciada (None = quitarla).
///
/// Se usa el certificado de jugador de Mojang (el que Minecraft usa para firmar el chat):
/// Mojang firma la llave pública para este UUID, y con la llave privada se firma la petición.
/// El token de Microsoft solo viaja a Mojang, nunca al servidor de capas.
pub async fn set(state: &auth::AuthState, root: &Path, cape: Option<String>) -> Result<Option<String>> {
    if let Some(c) = &cape {
        if !valid_id(c) {
            bail!(crate::i18n::t("Capa inválida", "Invalid cape"));
        }
    }
    let v = signed_put(state, root, "cape", cape.as_deref(), message).await?;
    Ok(v["cape"].as_str().map(str::to_string))
}

/// Pide el certificado de jugador a Mojang, firma `make_message(uuid, ts, value)` y lo manda a
/// `PUT /v1/me/<field>` con `{ <field>: value }`. Devuelve la respuesta del servidor.
async fn signed_put(
    state: &auth::AuthState,
    root: &Path,
    field: &str,
    value: Option<&str>,
    make_message: fn(&str, i64, Option<&str>) -> String,
) -> Result<Value> {
    use base64::Engine;
    use rsa::signature::{SignatureEncoding, Signer};

    let s = auth::session(state, root).await?;
    let uuid = s.account.uuid.replace('-', "").to_ascii_lowercase();

    // 1. Certificado de jugador
    let res = http()
        .post("https://api.minecraftservices.com/player/certificates")
        .bearer_auth(&s.token)
        .header("Content-Length", "0")
        .send()
        .await?;
    if !res.status().is_success() {
        bail!(tr!("Mojang no entregó tu certificado de jugador ({}). Si tu cuenta tiene el multijugador desactivado, no se pueden usar capas.", "Mojang didn't provide your player certificate ({}). If multiplayer is disabled on your account, capes can't be used.", res.status()));
    }
    let cert: Value = res.json().await?;
    let private_pem = cert["keyPair"]["privateKey"].as_str().context(crate::i18n::t("Certificado incompleto", "Incomplete certificate"))?;
    let public_pem = cert["keyPair"]["publicKey"].as_str().context(crate::i18n::t("Certificado incompleto", "Incomplete certificate"))?;
    let key_signature = cert["publicKeySignatureV2"].as_str().context(crate::i18n::t("Certificado incompleto", "Incomplete certificate"))?;
    let expires_at = cert["expiresAt"].as_str().context(crate::i18n::t("Certificado incompleto", "Incomplete certificate"))?;

    // 2. Firma de la petición
    let ts = std::time::SystemTime::now().duration_since(std::time::UNIX_EPOCH)?.as_secs() as i64;
    let signing = rsa::pkcs1v15::SigningKey::<rsa::sha2::Sha256>::new(private_key(private_pem)?);
    let signature = signing.sign(make_message(&uuid, ts, value).as_bytes()).to_vec();
    let b64 = base64::engine::general_purpose::STANDARD;

    // 3. El servidor de capas comprueba el certificado y la firma
    let mut body = json!({
        "uuid": uuid,
        "ts": ts,
        "publicKey": b64.encode(pem_der(public_pem)?),
        "expiresAt": expires_at,
        "keySignature": key_signature,
        "signature": b64.encode(signature),
    });
    body[field] = json!(value);
    let res = http().put(url(&format!("/v1/me/{field}"))).json(&body).send().await?;
    let status = res.status();
    let v: Value = res.json().await.unwrap_or(Value::Null);
    if !status.is_success() {
        bail!("{}", v["error"].as_str().unwrap_or(crate::i18n::t("No se pudo guardar el cambio", "Couldn't save the change")));
    }
    Ok(v)
}

// ---------- Alas (TiquiWings) ----------
// Van aparte de la capa: cada jugador puede tener una capa y unas alas a la vez.

fn wing_default_size() -> f32 {
    1.0
}

#[derive(Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct Wing {
    pub id: String,
    pub name: String,
    #[serde(default)]
    pub name_en: String,
    #[serde(default)]
    pub collection: String,
    #[serde(default)]
    pub series: String,
    /// Capa que hace conjunto con estas alas.
    #[serde(default)]
    pub set: String,
    /// Tamaño de un fotograma de UNA capa de profundidad (un ala, la derecha vista desde atrás).
    pub w: u32,
    pub h: u32,
    /// Capas de profundidad, una al lado de la otra en la textura.
    #[serde(default = "one")]
    pub layers: u32,
    /// Pixel donde el ala se une a la espalda.
    pub root_x: u32,
    pub root_y: u32,
    /// Columna donde se dobla el ala.
    pub joint: u32,
    #[serde(default = "one")]
    pub frames: u32,
    #[serde(default = "hundred")]
    pub frame_ms: u32,
    /// bird | bat | flutter | hover
    #[serde(default)]
    pub flap: String,
    /// Un bit por capa que brilla en la oscuridad.
    #[serde(default)]
    pub glow_mask: u32,
    /// 1 simple · 2 medio · 3 detallado
    #[serde(default)]
    pub detail: u32,
    #[serde(default = "wing_default_size")]
    pub size: f32,
    /// Tira de fotogramas como data URL.
    #[serde(default)]
    pub data_url: String,
}

/// Mensaje que se firma para cambiar las alas (debe coincidir con cloudflare/capes/src/index.js).
fn wings_message(uuid: &str, ts: i64, wings: Option<&str>) -> String {
    format!("tiquiwings:{uuid}:{ts}:{}", wings.unwrap_or(""))
}

/// Catálogo de alas con sus texturas como data URL.
pub async fn wing_catalog() -> Result<Vec<Wing>> {
    static C: OnceLock<Mutex<Option<Vec<Wing>>>> = OnceLock::new();
    let mut guard = C.get_or_init(|| Mutex::new(None)).lock().await;
    if let Some(c) = guard.as_ref() {
        return Ok(c.clone());
    }
    let list: Vec<Wing> = http()
        .get(url("/v1/wings"))
        .send()
        .await?
        .error_for_status()
        .context(crate::i18n::t("No se pudo cargar el catálogo de alas", "Couldn't load the wings catalog"))?
        .json()
        .await?;
    use futures::stream::{self, StreamExt, TryStreamExt};
    let out: Vec<Wing> = stream::iter(list.into_iter().filter(|w| valid_id(&w.id) && w.w <= 128 && w.h <= 128))
        .map(|mut w| async move {
            let bytes = http().get(url(&format!("/v1/wings/{}.png", w.id))).send().await?.error_for_status()?.bytes().await?;
            w.data_url = crate::skins::data_url(&bytes);
            anyhow::Ok(w)
        })
        .buffered(12)
        .try_collect()
        .await
        .context(crate::i18n::t("No se pudieron cargar las imágenes de las alas", "Couldn't load the wing images"))?;
    *guard = Some(out.clone());
    Ok(out)
}

/// Alas que tiene puestas la cuenta (o None).
pub async fn current_wings(uuid: &str) -> Result<Option<String>> {
    let uuid = uuid.replace('-', "");
    let v: Value = http().get(url(&format!("/v1/players/{uuid}"))).send().await?.error_for_status()?.json().await?;
    Ok(v["wings"]["id"].as_str().filter(|c| valid_id(c)).map(str::to_string))
}

/// Cambia las alas de la cuenta con sesión iniciada (None = quitarlas).
pub async fn set_wings(state: &auth::AuthState, root: &Path, wings: Option<String>) -> Result<Option<String>> {
    if let Some(w) = &wings {
        if !valid_id(w) {
            bail!(crate::i18n::t("Alas inválidas", "Invalid wings"));
        }
    }
    let v = signed_put(state, root, "wings", wings.as_deref(), wings_message).await?;
    Ok(v["wings"].as_str().map(str::to_string))
}

// ---------- Sombreros ----------
// Los dibuja TiquiClient; el modelo y la textura salen de cloudflare/capes/scripts/sombreros.

#[derive(Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct Hat {
    pub id: String,
    pub name: String,
    #[serde(default)]
    pub name_en: String,
    #[serde(default)]
    pub collection: String,
    /// Actualización en la que salió ("navidad").
    #[serde(default)]
    pub update: String,
    /// Cambia si se rediseña.
    #[serde(default)]
    pub rev: String,
    /// Miniatura como data URL.
    #[serde(default)]
    pub data_url: String,
}

/// Modelo y textura de un sombrero, para la vista 3D.
#[derive(Clone, Serialize)]
#[serde(rename_all = "camelCase")]
pub struct HatModel {
    pub model: Value,
    pub texture: String,
}

/// Mensaje que se firma para cambiar el sombrero (debe coincidir con cloudflare/capes/src/index.js).
fn hat_message(uuid: &str, ts: i64, hat: Option<&str>) -> String {
    format!("tiquihat:{uuid}:{ts}:{}", hat.unwrap_or(""))
}

/// Catálogo de sombreros con sus miniaturas.
pub async fn hat_catalog() -> Result<Vec<Hat>> {
    static C: OnceLock<Mutex<Option<Vec<Hat>>>> = OnceLock::new();
    let mut guard = C.get_or_init(|| Mutex::new(None)).lock().await;
    if let Some(c) = guard.as_ref() {
        return Ok(c.clone());
    }
    let list: Vec<Hat> = http()
        .get(url("/v1/hats"))
        .send()
        .await?
        .error_for_status()
        .context(crate::i18n::t("No se pudo cargar el catálogo de sombreros", "Couldn't load the hats catalog"))?
        .json()
        .await?;
    use futures::stream::{self, StreamExt, TryStreamExt};
    let out: Vec<Hat> = stream::iter(list.into_iter().filter(|h| valid_id(&h.id)))
        .map(|mut h| async move {
            let bytes = http().get(url(&format!("/v1/hats/{}.mini.png", h.id))).send().await?.error_for_status()?.bytes().await?;
            h.data_url = crate::skins::data_url(&bytes);
            anyhow::Ok(h)
        })
        .buffered(12)
        .try_collect()
        .await
        .context(crate::i18n::t("No se pudieron cargar las imágenes de los sombreros", "Couldn't load the hat images"))?;
    *guard = Some(out.clone());
    Ok(out)
}

/// Modelo 3D de un sombrero del catálogo.
pub async fn hat_model(id: &str) -> Result<HatModel> {
    static C: OnceLock<Mutex<std::collections::HashMap<String, HatModel>>> = OnceLock::new();
    if !valid_id(id) {
        bail!(crate::i18n::t("Sombrero inválido", "Invalid hat"));
    }
    let mut cache = C.get_or_init(Default::default).lock().await;
    if let Some(m) = cache.get(id) {
        return Ok(m.clone());
    }
    let model: Value = http().get(url(&format!("/v1/hats/{id}.json"))).send().await?.error_for_status()?.json().await?;
    let png = http().get(url(&format!("/v1/hats/{id}.png"))).send().await?.error_for_status()?.bytes().await?;
    let out = HatModel { model, texture: crate::skins::data_url(&png) };
    cache.insert(id.to_string(), out.clone());
    Ok(out)
}

/// Sombrero que tiene puesto la cuenta (o None).
pub async fn current_hat(uuid: &str) -> Result<Option<String>> {
    let uuid = uuid.replace('-', "");
    let v: Value = http().get(url(&format!("/v1/players/{uuid}"))).send().await?.error_for_status()?.json().await?;
    Ok(v["hat"]["id"].as_str().filter(|c| valid_id(c)).map(str::to_string))
}

/// Cambia el sombrero de la cuenta con sesión iniciada (None = quitarlo).
pub async fn set_hat(state: &auth::AuthState, root: &Path, hat: Option<String>) -> Result<Option<String>> {
    if hat.as_deref().is_some_and(|h| !valid_id(h)) {
        bail!(crate::i18n::t("Sombrero inválido", "Invalid hat"));
    }
    let v = signed_put(state, root, "hat", hat.as_deref(), hat_message).await?;
    Ok(v["hat"].as_str().map(str::to_string))
}

// ---------- Mascotas ----------
// El modelo, la textura y los accesorios salen de cloudflare/capes/scripts/mascotas.

/// Mascota, color o accesorio del catálogo.
#[derive(Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct PetItem {
    pub id: String,
    pub name: String,
    #[serde(default)]
    pub name_en: String,
    #[serde(default)]
    pub collection: String,
    /// Cambia si se rediseña.
    #[serde(default)]
    pub rev: String,
    /// Color de muestra ("#rrggbb" o "arcoiris").
    #[serde(default)]
    pub muestra: String,
    /// Miniatura como data URL.
    #[serde(default)]
    pub data_url: String,
}

#[derive(Clone, Serialize, Deserialize)]
pub struct PetCatalog {
    pub pets: Vec<PetItem>,
    pub colors: Vec<PetItem>,
    pub accessories: Vec<PetItem>,
}

/// Piezas de un país (International Update).
#[derive(Clone, Serialize, Deserialize)]
pub struct World {
    pub id: String,
    pub capes: Vec<Cape>,
    pub wings: Vec<Wing>,
    pub hats: Vec<Hat>,
    pub pets: Vec<PetItem>,
}

/// Piezas de un país con sus imágenes. Se piden solo al abrir el país y se guardan en memoria.
pub async fn world(country: &str) -> Result<World> {
    static C: OnceLock<Mutex<std::collections::HashMap<String, World>>> = OnceLock::new();
    if country.len() != 2 || !country.bytes().all(|c| c.is_ascii_lowercase()) {
        bail!(crate::i18n::t("País inválido", "Invalid country"));
    }
    let cache = C.get_or_init(Default::default);
    if let Some(w) = cache.lock().await.get(country) {
        return Ok(w.clone());
    }
    let mut out: World = http()
        .get(url(&format!("/v1/world/{country}")))
        .send()
        .await?
        .error_for_status()
        .context(crate::i18n::t("No se pudo cargar este país", "Couldn't load this country"))?
        .json()
        .await?;
    out.capes.retain(|c| valid_id(&c.id) && (1..=16).contains(&c.scale));
    out.wings.retain(|w| valid_id(&w.id) && w.w <= 128 && w.h <= 128);
    out.hats.retain(|h| valid_id(&h.id));
    out.pets.retain(|p| valid_id(&p.id));
    let mut paths: Vec<String> = Vec::new();
    paths.extend(out.capes.iter().map(|c| format!("/v1/capes/{}.hd.png", c.id)));
    paths.extend(out.wings.iter().map(|w| format!("/v1/wings/{}.png", w.id)));
    paths.extend(out.hats.iter().map(|h| format!("/v1/hats/{}.mini.png?v={}", h.id, h.rev)));
    paths.extend(out.pets.iter().map(|p| format!("/v1/pets/{}.mini.png?v={}", p.id, p.rev)));
    use futures::stream::{self, StreamExt, TryStreamExt};
    let images: Vec<String> = stream::iter(paths)
        .map(|path| async move {
            let bytes = http().get(url(&path)).send().await?.error_for_status()?.bytes().await?;
            anyhow::Ok(crate::skins::data_url(&bytes))
        })
        .buffered(16)
        .try_collect()
        .await
        .context(crate::i18n::t("No se pudieron cargar las imágenes de este país", "Couldn't load this country's images"))?;
    // En el mismo orden en que se pidieron.
    let slots = (out.capes.iter_mut().map(|c| &mut c.data_url))
        .chain(out.wings.iter_mut().map(|w| &mut w.data_url))
        .chain(out.hats.iter_mut().map(|h| &mut h.data_url))
        .chain(out.pets.iter_mut().map(|p| &mut p.data_url));
    for (slot, image) in slots.zip(images) {
        *slot = image;
    }
    cache.lock().await.insert(country.to_string(), out.clone());
    Ok(out)
}

/// Mensaje que se firma para cambiar la mascota (debe coincidir con cloudflare/capes/src/index.js).
fn pet_message(uuid: &str, ts: i64, pet: Option<&str>) -> String {
    format!("tiquipet:{uuid}:{ts}:{}", pet.unwrap_or(""))
}

/// Mascota personalizada: "id:color:accesorio:lado:tamaño" (accesorio "-" = ninguno).
fn valid_pet(v: &str) -> bool {
    let p: Vec<&str> = v.split(':').collect();
    matches!(p[..], [id, color, acc, lado, tam]
        if valid_id(id) && valid_id(color) && (acc == "-" || valid_id(acc)) && matches!(lado, "d" | "i") && matches!(tam, "chica" | "normal" | "grande"))
}

/// Catálogo de mascotas, colores y accesorios con sus miniaturas.
pub async fn pet_catalog() -> Result<PetCatalog> {
    static C: OnceLock<Mutex<Option<PetCatalog>>> = OnceLock::new();
    let mut guard = C.get_or_init(|| Mutex::new(None)).lock().await;
    if let Some(c) = guard.as_ref() {
        return Ok(c.clone());
    }
    let mut out: PetCatalog = http()
        .get(url("/v1/pets"))
        .send()
        .await?
        .error_for_status()
        .context(crate::i18n::t("No se pudo cargar el catálogo de mascotas", "Couldn't load the pets catalog"))?
        .json()
        .await?;
    use futures::stream::{self, StreamExt, TryStreamExt};
    for (dir, list) in [("", &mut out.pets), ("acc/", &mut out.accessories)] {
        *list = stream::iter(std::mem::take(list).into_iter().filter(|h| valid_id(&h.id)))
            .map(|mut h| async move {
                let path = format!("/v1/pets/{dir}{}.mini.png?v={}", h.id, h.rev);
                let bytes = http().get(url(&path)).send().await?.error_for_status()?.bytes().await?;
                h.data_url = crate::skins::data_url(&bytes);
                anyhow::Ok(h)
            })
            .buffered(16)
            .try_collect()
            .await
            .context(crate::i18n::t("No se pudieron cargar las imágenes de las mascotas", "Couldn't load the pet images"))?;
    }
    *guard = Some(out.clone());
    Ok(out)
}

/// Modelo 3D de una mascota, o de un accesorio.
pub async fn pet_model(id: &str, accessory: bool) -> Result<HatModel> {
    static C: OnceLock<Mutex<std::collections::HashMap<String, HatModel>>> = OnceLock::new();
    if !valid_id(id) {
        bail!(crate::i18n::t("Mascota inválida", "Invalid pet"));
    }
    let key = format!("{}{id}", if accessory { "acc/" } else { "" });
    let mut cache = C.get_or_init(Default::default).lock().await;
    if let Some(m) = cache.get(&key) {
        return Ok(m.clone());
    }
    let model: Value = http().get(url(&format!("/v1/pets/{key}.json"))).send().await?.error_for_status()?.json().await?;
    let png = http().get(url(&format!("/v1/pets/{key}.png"))).send().await?.error_for_status()?.bytes().await?;
    let out = HatModel { model, texture: crate::skins::data_url(&png) };
    cache.insert(key, out.clone());
    Ok(out)
}

/// Mascota de la cuenta con su personalización (o None).
pub async fn current_pet(uuid: &str) -> Result<Option<String>> {
    let uuid = uuid.replace('-', "");
    let v: Value = http().get(url(&format!("/v1/players/{uuid}"))).send().await?.error_for_status()?.json().await?;
    Ok(v["pet"]["valor"].as_str().filter(|c| valid_pet(c)).map(str::to_string))
}

/// Cambia la mascota de la cuenta con sesión iniciada (None = quitarla).
pub async fn set_pet(state: &auth::AuthState, root: &Path, pet: Option<String>) -> Result<Option<String>> {
    if pet.as_deref().is_some_and(|p| !valid_pet(p)) {
        bail!(crate::i18n::t("Mascota inválida", "Invalid pet"));
    }
    let v = signed_put(state, root, "pet", pet.as_deref(), pet_message).await?;
    Ok(v["pet"].as_str().map(str::to_string))
}

// ---------- Partners ----------
// Streamers con cosméticos exclusivos. Se reclaman mientras transmiten y quien los reclamó los
// conserva; todo lo decide el servidor (cloudflare/capes/src/campanas.js).

/// Cosmético que todavía no se revela: el servidor solo dice de qué tipo es.
#[derive(Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct Silhouette {
    /// "pet", "hat", "wings" o "cape".
    pub kind: String,
    #[serde(default)]
    pub data_url: String,
}

#[derive(Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct Partner {
    pub id: String,
    pub name: String,
    /// Canal de Twitch.
    pub twitch: String,
    /// Color de su sección ("#rrggbb").
    #[serde(default)]
    pub color: String,
    /// Se puede reclamar ahora.
    #[serde(default)]
    pub live: bool,
    /// Todavía no se estrena: solo trae siluetas.
    #[serde(default)]
    pub soon: bool,
    /// Regalos del staff: solo se le enseñan a quien los tiene.
    #[serde(default)]
    pub staff: bool,
    #[serde(default)]
    pub silhouettes: Vec<Silhouette>,
    #[serde(default)]
    pub capes: Vec<Cape>,
    #[serde(default)]
    pub wings: Vec<Wing>,
    #[serde(default)]
    pub hats: Vec<Hat>,
    #[serde(default)]
    pub pets: Vec<PetItem>,
}

/// Mensaje que se firma para reclamar (debe coincidir con cloudflare/capes/src/index.js).
fn claim_message(uuid: &str, ts: i64, partner: Option<&str>) -> String {
    format!("tiquiclaim:{uuid}:{ts}:{}", partner.unwrap_or(""))
}

/// Lo que viene del servidor va a un enlace y a un color de la interfaz: solo se acepta lo esperado.
fn valid_partner(p: &Partner) -> bool {
    valid_id(&p.id) && (1..=25).contains(&p.twitch.len()) && p.twitch.bytes().all(|c| c.is_ascii_alphanumeric() || c == b'_')
}
fn valid_color(c: &str) -> bool {
    c.len() == 7 && c.starts_with('#') && c[1..].bytes().all(|b| b.is_ascii_hexdigit())
}

/// Imagen de un exclusivo como data URL; se descarga una sola vez por sesión.
async fn exclusive_image(path: String) -> Result<String> {
    static C: OnceLock<Mutex<std::collections::HashMap<String, String>>> = OnceLock::new();
    let cache = C.get_or_init(Default::default);
    if let Some(u) = cache.lock().await.get(&path) {
        return Ok(u.clone());
    }
    let bytes = http().get(url(&path)).send().await?.error_for_status()?.bytes().await?;
    let out = crate::skins::data_url(&bytes);
    cache.lock().await.insert(path, out.clone());
    Ok(out)
}

/// Partners con sus exclusivos. No se guarda en memoria: "live" cambia cuando empieza o termina el directo.
pub async fn partners() -> Result<Vec<Partner>> {
    let res = http().get(url("/v1/partners")).send().await?;
    if res.status() == 404 {
        return Ok(vec![]); // servidor sin campañas
    }
    let mut out: Vec<Partner> = res
        .error_for_status()
        .context(crate::i18n::t("No se pudieron cargar los partners", "Couldn't load the partners"))?
        .json()
        .await?;
    out.retain(valid_partner);
    for p in &mut out {
        if !valid_color(&p.color) {
            p.color = String::new();
        }
        p.capes.retain(|c| valid_id(&c.id) && (1..=16).contains(&c.scale));
        p.wings.retain(|w| valid_id(&w.id) && w.w <= 128 && w.h <= 128);
        p.hats.retain(|h| valid_id(&h.id));
        p.pets.retain(|h| valid_id(&h.id));
        // Si falla una imagen se ve el cuadro vacío, pero la sección sigue funcionando.
        p.silhouettes.truncate(24);
        for (i, s) in p.silhouettes.iter_mut().enumerate() {
            s.data_url = exclusive_image(format!("/v1/partners/{}/{i}.png", p.id)).await.unwrap_or_default();
        }
        for c in &mut p.capes {
            c.data_url = exclusive_image(format!("/v1/capes/{}.hd.png", c.id)).await.unwrap_or_default();
        }
        for w in &mut p.wings {
            w.data_url = exclusive_image(format!("/v1/wings/{}.png", w.id)).await.unwrap_or_default();
        }
        for h in &mut p.hats {
            h.data_url = exclusive_image(format!("/v1/hats/{}.mini.png", h.id)).await.unwrap_or_default();
        }
        for h in &mut p.pets {
            h.data_url = exclusive_image(format!("/v1/pets/{}.mini.png", h.id)).await.unwrap_or_default();
        }
    }
    Ok(out)
}

/// Exclusivos que ya reclamó la cuenta: "hat:id", "pet:id", "wings:id" o "cape:id".
pub async fn claims(uuid: &str) -> Result<Vec<String>> {
    let uuid = uuid.replace('-', "");
    let res = http().get(url(&format!("/v1/players/{uuid}/claims"))).send().await?;
    if res.status() == 404 {
        return Ok(vec![]);
    }
    Ok(res.error_for_status()?.json().await?)
}

/// Reclama los exclusivos de un partner para la cuenta con sesión iniciada.
pub async fn claim(state: &auth::AuthState, root: &Path, partner: String) -> Result<Vec<String>> {
    if !valid_id(&partner) {
        bail!(crate::i18n::t("Partner inválido", "Invalid partner"));
    }
    let v = signed_put(state, root, "claim", Some(&partner), claim_message).await?;
    Ok(serde_json::from_value(v["items"].clone()).unwrap_or_default())
}

/// Jar del mod para esta versión de Minecraft y este motor. Desde la 26 un jar sirve para toda su
/// familia (26.4 → 26.4.x); antes, solo para la versión exacta (1.21.1 no es 1.21.11).
fn jar_for(version: &str, loader: &str) -> Option<&'static [u8]> {
    MOD_JARS
        .iter()
        .find(|(v, loaders, _)| {
            let familia = !v.starts_with("1.") && version.strip_prefix(v).is_some_and(|rest| rest.starts_with('.'));
            (version == *v || familia) && loaders.contains(&loader)
        })
        .map(|(_, _, jar)| *jar)
}

/// Antes de jugar: pone o quita el mod TiquiCapes en la carpeta de mods de la instancia.
pub fn sync_mod(game_dir: &Path, inst: &Instance, enabled: bool) -> Result<()> {
    let target = game_dir.join("mods").join(MOD_FILE);
    // TiquiClient ya dibuja los cosméticos: con los dos se verían dobles.
    let jar = if enabled && !crate::tiquiclient::is_client(inst) { jar_for(&inst.version, &inst.loader) } else { None };
    match jar {
        Some(bytes) => {
            if std::fs::read(&target).ok().as_deref() != Some(bytes) {
                std::fs::create_dir_all(game_dir.join("mods"))?;
                std::fs::write(&target, bytes)?;
            }
        }
        None => {
            if target.exists() {
                std::fs::remove_file(&target)?;
            }
        }
    }
    Ok(())
}

/// Para ocultar el mod de la lista de mods de la instancia.
pub fn is_mod_file(file: &str) -> bool {
    file == MOD_FILE || file == format!("{MOD_FILE}.disabled")
}

/// Versiones con cosméticos en instancias normales, sin repetir.
pub fn supported_versions() -> Vec<String> {
    let mut out: Vec<String> = MOD_JARS.iter().map(|(v, _, _)| v.to_string()).collect();
    out.dedup();
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn firma() {
        use rsa::pkcs8::EncodePrivateKey;
        use rsa::signature::{SignatureEncoding, Signer, Verifier};
        let key = rsa::RsaPrivateKey::new(&mut rand_core::OsRng, 1024).unwrap();
        let pem = key.to_pkcs8_pem(Default::default()).unwrap().replace("PRIVATE KEY", "RSA PRIVATE KEY");
        let parsed = private_key(&pem).unwrap();
        let msg = message("abc", 1, Some("rana"));
        assert_eq!(msg, "tiquicapes:abc:1:rana");
        let sig = rsa::pkcs1v15::SigningKey::<rsa::sha2::Sha256>::new(parsed).sign(msg.as_bytes());
        let vk = rsa::pkcs1v15::VerifyingKey::<rsa::sha2::Sha256>::new(key.to_public_key());
        assert!(vk.verify(msg.as_bytes(), &rsa::pkcs1v15::Signature::try_from(sig.to_vec().as_slice()).unwrap()).is_ok());
        assert_eq!(message("abc", 1, None), "tiquicapes:abc:1:");
        assert_eq!(wings_message("abc", 1, Some("fuego")), "tiquiwings:abc:1:fuego");
        assert_eq!(hat_message("abc", 1, Some("arbol")), "tiquihat:abc:1:arbol");
        assert_eq!(pet_message("abc", 1, Some("danta:natural:-:d:normal")), "tiquipet:abc:1:danta:natural:-:d:normal");
    }

    #[test]
    fn partners() {
        assert_eq!(claim_message("abc", 1, Some("demo")), "tiquiclaim:abc:1:demo");
        // Tal como lo manda el servidor: sin imágenes y con campos de más o de menos.
        let p: Partner = serde_json::from_value(json!({
            "id": "demo", "name": "Demo", "twitch": "Canal_Demo", "color": "#ff4fc3", "live": true, "capes": [],
            "hats": [{ "id": "x_gorro", "name": "Gorro", "nameEn": "Hat", "rev": "r1" }],
            "pets": [{ "id": "x_pet", "name": "Mascota", "otro": 1 }]
        }))
        .unwrap();
        assert!(valid_partner(&p) && p.live && p.hats[0].name_en == "Hat" && p.wings.is_empty());
        // Uno que todavía no se estrena.
        let s: Partner = serde_json::from_value(json!({
            "id": "s", "name": "S", "twitch": "s", "soon": true, "silhouettes": [{ "kind": "hat" }]
        }))
        .unwrap();
        assert!(s.soon && !s.staff && s.silhouettes[0].kind == "hat" && !p.soon);
        let con = |twitch: &str| valid_partner(&Partner { twitch: twitch.into(), ..p.clone() });
        assert!(con("a_1") && !con("") && !con("x/../y") && !con("a?b") && !con(&"x".repeat(26)));
        assert!(valid_color("#a0B1c2") && !valid_color("red") && !valid_color("#12345;") && !valid_color("#ñ1234"));
    }

    #[test]
    fn mascotas() {
        assert!(valid_pet("perezoso_tres:dorado:chonete:i:grande") && valid_pet("danta:natural:-:d:normal"));
        assert!(!valid_pet("danta") && !valid_pet("danta:natural:-:x:normal") && !valid_pet("../x:natural:-:d:normal"));
        assert!(!valid_pet("danta:natural:-:d:gigante") && !valid_pet("danta:natural:-:d:normal:x"));
    }

    #[test]
    fn versions() {
        for motor in ["fabric", "quilt", "forge", "neoforge"] {
            for v in ["26.4", "26.4.1", "26.3", "26.3.1", "1.21.11", "1.21.1"] {
                assert!(jar_for(v, motor).is_some(), "{v} {motor}");
            }
            assert!(jar_for("26.31", motor).is_none() && jar_for("27.1", motor).is_none());
            assert!(jar_for("1.21", motor).is_none() && jar_for("1.21.12", motor).is_none());
        }
        assert!(jar_for("1.20.1", "forge").is_some() && jar_for("1.16.5", "fabric").is_some());
        // En la 1.20.4 Forge todavía usa SRG y NeoForge ya no.
        assert_ne!(jar_for("1.20.4", "forge"), jar_for("1.20.4", "neoforge"));
        // Cada motor recibe su propio jar, y sin motor no hay mods.
        assert_ne!(jar_for("1.20.1", "forge"), jar_for("1.20.1", "fabric"));
        assert!(jar_for("1.21.1", "forge") != jar_for("1.21.11", "forge"));
        assert!(jar_for("1.8.9", "forge").is_none() && jar_for("26.4.1", "vanilla").is_none());
        assert_eq!(supported_versions().iter().filter(|v| *v == "1.20.1").count(), 1);
        assert!(valid_id("rana") && !valid_id("../x") && !valid_id(""));
    }
}
