//! Skins y capas con la API oficial de Minecraft, más una biblioteca local
//! de skins para cambiar rápido entre ellas.

use crate::auth;
use crate::download::http;
use crate::instances::now;
use anyhow::{Context, Result, anyhow, bail};
use base64::Engine;
use serde::{Deserialize, Serialize};
use serde_json::{Value, json};
use std::path::{Path, PathBuf};

const MC_API: &str = "https://api.minecraftservices.com";

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
pub struct SkinInfo {
    pub variant: String,
    pub data_url: String,
}

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
pub struct CapeInfo {
    pub id: String,
    pub alias: String,
    pub active: bool,
    pub data_url: String,
}

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
pub struct SkinProfile {
    pub name: String,
    pub uuid: String,
    pub skin: Option<SkinInfo>,
    pub capes: Vec<CapeInfo>,
}

#[derive(Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct LibrarySkin {
    pub id: String,
    pub name: String,
    pub variant: String,
    pub added: u64,
    #[serde(default, skip_deserializing)]
    pub data_url: String,
}

pub(crate) fn data_url(bytes: &[u8]) -> String {
    format!("data:image/png;base64,{}", base64::engine::general_purpose::STANDARD.encode(bytes))
}

/// Descarga una textura y la devuelve como data URL (así la interfaz no depende de CORS).
async fn texture(url: &str) -> Result<String> {
    let url = url.replace("http://", "https://");
    let bytes = http().get(&url).send().await?.error_for_status()?.bytes().await?;
    Ok(data_url(&bytes))
}

/// Una skin válida es un PNG de 64×64 (o 64×32, formato antiguo).
pub fn validate_png(bytes: &[u8]) -> Result<()> {
    const SIG: [u8; 8] = [0x89, b'P', b'N', b'G', 0x0D, 0x0A, 0x1A, 0x0A];
    if bytes.len() < 24 || bytes[..8] != SIG {
        bail!(crate::i18n::t("El archivo no es un PNG válido", "The file isn't a valid PNG"));
    }
    let w = u32::from_be_bytes(bytes[16..20].try_into()?);
    let h = u32::from_be_bytes(bytes[20..24].try_into()?);
    if w != 64 || (h != 64 && h != 32) {
        bail!(tr!("La skin debe medir 64×64 píxeles (esta mide {w}×{h})", "The skin must be 64×64 pixels (this one is {w}×{h})"));
    }
    if bytes.len() > 24 * 1024 {
        bail!(crate::i18n::t("La skin pesa demasiado (máximo 24 KB)", "The skin is too large (24 KB max)"));
    }
    Ok(())
}

fn check_variant(v: &str) -> Result<()> {
    if v != "classic" && v != "slim" {
        bail!(crate::i18n::t("Modelo inválido: usa classic o slim", "Invalid model: use classic or slim"));
    }
    Ok(())
}

async fn api_result(res: reqwest::Response) -> Result<Value> {
    let status = res.status().as_u16();
    if status == 429 {
        bail!(crate::i18n::t("Mojang limita los cambios seguidos. Espera un minuto y vuelve a intentar.", "Mojang limits changes in a row. Wait a minute and try again."));
    }
    if status == 401 {
        bail!(crate::i18n::t("Tu sesión expiró. Vuelve a iniciar sesión.", "Your session expired. Sign in again."));
    }
    let body: Value = res.json().await.unwrap_or_default();
    if status >= 400 {
        let msg = body["errorMessage"].as_str().or(body["error"].as_str()).unwrap_or(crate::i18n::t("error desconocido", "unknown error"));
        bail!(tr!("Mojang rechazó el cambio: {msg}", "Mojang rejected the change: {msg}"));
    }
    Ok(body)
}

async fn build_profile(p: &Value) -> Result<SkinProfile> {
    let skin = match p["skins"]
        .as_array()
        .and_then(|a| a.iter().find(|s| s["state"] == "ACTIVE"))
    {
        Some(s) => Some(SkinInfo {
            variant: if s["variant"].as_str() == Some("SLIM") { "slim" } else { "classic" }.into(),
            data_url: texture(s["url"].as_str().unwrap_or_default()).await?,
        }),
        None => None,
    };
    let mut capes = Vec::new();
    for c in p["capes"].as_array().into_iter().flatten() {
        let url = c["url"].as_str().unwrap_or_default();
        capes.push(CapeInfo {
            id: c["id"].as_str().unwrap_or_default().to_string(),
            alias: c["alias"].as_str().unwrap_or("Capa").to_string(),
            active: c["state"] == "ACTIVE",
            data_url: texture(url).await.unwrap_or_default(),
        });
    }
    Ok(SkinProfile {
        name: p["name"].as_str().unwrap_or_default().to_string(),
        uuid: p["id"].as_str().unwrap_or_default().to_string(),
        skin,
        capes,
    })
}

pub async fn profile(state: &auth::AuthState, root: &Path) -> Result<SkinProfile> {
    let s = auth::session(state, root).await?;
    build_profile(&auth::fetch_profile(&s.token).await?).await
}

pub async fn upload(state: &auth::AuthState, root: &Path, bytes: Vec<u8>, variant: &str) -> Result<SkinProfile> {
    validate_png(&bytes)?;
    check_variant(variant)?;
    let s = auth::session(state, root).await?;
    let part = reqwest::multipart::Part::bytes(bytes).file_name("skin.png").mime_str("image/png")?;
    let form = reqwest::multipart::Form::new().text("variant", variant.to_string()).part("file", part);
    let res = http()
        .post(format!("{MC_API}/minecraft/profile/skins"))
        .bearer_auth(&s.token)
        .multipart(form)
        .send()
        .await?;
    build_profile(&api_result(res).await?).await
}

pub async fn reset(state: &auth::AuthState, root: &Path) -> Result<SkinProfile> {
    let s = auth::session(state, root).await?;
    let res = http()
        .delete(format!("{MC_API}/minecraft/profile/skins/active"))
        .bearer_auth(&s.token)
        .send()
        .await?;
    build_profile(&api_result(res).await?).await
}

pub async fn set_cape(state: &auth::AuthState, root: &Path, cape: Option<String>) -> Result<SkinProfile> {
    let s = auth::session(state, root).await?;
    let req = match cape {
        Some(id) => http()
            .put(format!("{MC_API}/minecraft/profile/capes/active"))
            .json(&json!({ "capeId": id })),
        None => http().delete(format!("{MC_API}/minecraft/profile/capes/active")),
    };
    let res = req.bearer_auth(&s.token).send().await?;
    build_profile(&api_result(res).await?).await
}

/// Lee un PNG del disco (elegido por el usuario) y lo devuelve como data URL para la vista previa.
pub fn read_file(path: &str) -> Result<(Vec<u8>, String)> {
    let bytes = std::fs::read(path).context(crate::i18n::t("No se pudo leer el archivo", "Couldn't read the file"))?;
    validate_png(&bytes)?;
    let url = data_url(&bytes);
    Ok((bytes, url))
}

// ---------- Biblioteca local ----------

fn lib_dir(root: &Path) -> PathBuf {
    root.join("skins")
}

fn check_id(id: &str) -> Result<()> {
    if id.is_empty() || !id.chars().all(|c| c.is_ascii_alphanumeric()) {
        bail!(crate::i18n::t("Id de skin inválido", "Invalid skin id"));
    }
    Ok(())
}

fn load_index(root: &Path) -> Vec<LibrarySkin> {
    std::fs::read(lib_dir(root).join("skins.json"))
        .ok()
        .and_then(|b| serde_json::from_slice(&b).ok())
        .unwrap_or_default()
}

fn save_index(root: &Path, list: &[LibrarySkin]) -> Result<()> {
    std::fs::create_dir_all(lib_dir(root))?;
    std::fs::write(lib_dir(root).join("skins.json"), serde_json::to_vec_pretty(list)?)?;
    Ok(())
}

pub fn library_list(root: &Path) -> Vec<LibrarySkin> {
    let mut list = load_index(root);
    for s in &mut list {
        if let Ok(b) = std::fs::read(lib_dir(root).join(format!("{}.png", s.id))) {
            s.data_url = data_url(&b);
        }
    }
    list.retain(|s| !s.data_url.is_empty());
    list.sort_by_key(|s| std::cmp::Reverse(s.added));
    list
}

pub fn library_add(root: &Path, bytes: &[u8], name: &str, variant: &str) -> Result<()> {
    validate_png(bytes)?;
    check_variant(variant)?;
    let name = name.trim();
    let name = if name.is_empty() { "Mi skin" } else { name };
    let id = format!("{:x}", now());
    std::fs::create_dir_all(lib_dir(root))?;
    std::fs::write(lib_dir(root).join(format!("{id}.png")), bytes)?;
    let mut list = load_index(root);
    list.push(LibrarySkin {
        id,
        name: name.chars().take(32).collect(),
        variant: variant.to_string(),
        added: now(),
        data_url: String::new(),
    });
    save_index(root, &list)
}

pub fn library_bytes(root: &Path, id: &str) -> Result<(Vec<u8>, String)> {
    check_id(id)?;
    let entry = load_index(root)
        .into_iter()
        .find(|s| s.id == id)
        .ok_or_else(|| anyhow!(crate::i18n::t("La skin no existe", "The skin doesn't exist")))?;
    let bytes = std::fs::read(lib_dir(root).join(format!("{id}.png")))?;
    Ok((bytes, entry.variant))
}

pub fn library_delete(root: &Path, id: &str) -> Result<()> {
    check_id(id)?;
    let mut list = load_index(root);
    list.retain(|s| s.id != id);
    let _ = std::fs::remove_file(lib_dir(root).join(format!("{id}.png")));
    save_index(root, &list)
}
