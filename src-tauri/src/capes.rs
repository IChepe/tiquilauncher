//! Capas de TiquiLauncher.
//!
//! - El catálogo y la capa de cada jugador viven en el servidor `cloudflare/capes`.
//! - Para cambiar la capa se demuestra la identidad con el certificado de jugador de Mojang
//!   (ver `set`): el token de la cuenta solo va a Mojang.
//! - Cada capa tiene `<id>.hd.png` (textura de 64·s × 32·s) y, si es animada, `<id>.anim.png`
//!   (la cara de afuera de cada fotograma, 10s × 16s, una debajo de otra).
//! - En el juego las dibuja el mod TiquiCapes (`mod/tiquicapes`), que el launcher copia a las
//!   instancias con mods (Fabric, Quilt, NeoForge y Forge) de las versiones soportadas.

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
const MOD_FILE: &str = "tiquicapes.jar";

/// Jars del mod incluidos en el launcher, por versión de Minecraft.
const MOD_JARS: &[(&str, &[u8])] = &[("26.3", include_bytes!("../mods/tiquicapes-26.3.jar"))];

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
    let bytes = http().get(format!("{API}/v1/capes/{path}")).send().await?.error_for_status()?.bytes().await?;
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
        .get(format!("{API}/v1/capes"))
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
    let v: Value = http().get(format!("{API}/v1/players/{uuid}")).send().await?.error_for_status()?.json().await?;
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
    use base64::Engine;
    use rsa::signature::{SignatureEncoding, Signer};

    if let Some(c) = &cape {
        if !valid_id(c) {
            bail!(crate::i18n::t("Capa inválida", "Invalid cape"));
        }
    }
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
    let signature = signing.sign(message(&uuid, ts, cape.as_deref()).as_bytes()).to_vec();
    let b64 = base64::engine::general_purpose::STANDARD;

    // 3. El servidor de capas comprueba el certificado y la firma
    let res = http()
        .put(format!("{API}/v1/me/cape"))
        .json(&json!({
            "uuid": uuid,
            "ts": ts,
            "cape": cape,
            "publicKey": b64.encode(pem_der(public_pem)?),
            "expiresAt": expires_at,
            "keySignature": key_signature,
            "signature": b64.encode(signature),
        }))
        .send()
        .await?;
    let status = res.status();
    let v: Value = res.json().await.unwrap_or(Value::Null);
    if !status.is_success() {
        bail!("{}", v["error"].as_str().unwrap_or(crate::i18n::t("No se pudo cambiar la capa", "Couldn't change the cape")));
    }
    Ok(v["cape"].as_str().map(str::to_string))
}

/// Jar del mod para esta versión de Minecraft (26.3 sirve para 26.3.x).
fn jar_for(version: &str) -> Option<&'static [u8]> {
    MOD_JARS
        .iter()
        .find(|(v, _)| version == *v || version.strip_prefix(v).is_some_and(|rest| rest.starts_with('.')))
        .map(|(_, jar)| *jar)
}

/// Antes de jugar: pone o quita el mod TiquiCapes en la carpeta de mods de la instancia.
pub fn sync_mod(game_dir: &Path, inst: &Instance, enabled: bool) -> Result<()> {
    let target = game_dir.join("mods").join(MOD_FILE);
    // El mismo jar sirve para los cuatro cargadores (ver mod/tiquicapes/build.gradle).
    let modded = matches!(inst.loader.as_str(), "fabric" | "quilt" | "neoforge" | "forge");
    let jar = if enabled && modded { jar_for(&inst.version) } else { None };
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

pub fn supported_versions() -> Vec<String> {
    MOD_JARS.iter().map(|(v, _)| v.to_string()).collect()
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
    }

    #[test]
    fn versions() {
        assert!(jar_for("26.3").is_some());
        assert!(jar_for("26.3.1").is_some());
        assert!(jar_for("26.31").is_none());
        assert!(jar_for("26.2").is_none());
        assert!(valid_id("rana") && !valid_id("../x") && !valid_id(""));
    }
}
