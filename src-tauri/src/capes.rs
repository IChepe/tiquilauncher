//! Capas de TiquiLauncher.
//!
//! - El catálogo y la capa de cada jugador viven en el servidor `cloudflare/capes`.
//! - Para cambiar la capa se demuestra la identidad con el sistema de Mojang (join + hasJoined),
//!   igual que al entrar a un servidor de Minecraft: el token de la cuenta solo va a Mojang.
//! - En el juego las dibuja el mod TiquiCapes (`mod/tiquicapes`), que el launcher copia a las
//!   instancias Fabric/Quilt de las versiones soportadas.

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

#[derive(Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct Cape {
    pub id: String,
    pub name: String,
    #[serde(default)]
    pub data_url: String,
}

fn cache() -> &'static Mutex<Option<Vec<Cape>>> {
    static C: OnceLock<Mutex<Option<Vec<Cape>>>> = OnceLock::new();
    C.get_or_init(|| Mutex::new(None))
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
        .context("No se pudo cargar el catálogo de capas")?
        .json()
        .await?;
    let mut out = Vec::new();
    for mut c in list.into_iter().filter(|c| valid_id(&c.id)) {
        let bytes = http().get(format!("{API}/v1/capes/{}.png", c.id)).send().await?.error_for_status()?.bytes().await?;
        c.data_url = crate::skins::data_url(&bytes);
        out.push(c);
    }
    *guard = Some(out.clone());
    Ok(out)
}

/// Capa de TiquiLauncher que tiene puesta la cuenta (o None).
pub async fn current(uuid: &str) -> Result<Option<String>> {
    let uuid = uuid.replace('-', "");
    let v: Value = http().get(format!("{API}/v1/players/{uuid}")).send().await?.error_for_status()?.json().await?;
    Ok(v["cape"].as_str().filter(|c| valid_id(c)).map(str::to_string))
}

/// Cambia la capa de la cuenta con sesión iniciada (None = quitarla).
pub async fn set(state: &auth::AuthState, root: &Path, cape: Option<String>) -> Result<Option<String>> {
    if let Some(c) = &cape {
        if !valid_id(c) {
            bail!("Capa inválida");
        }
    }
    let s = auth::session(state, root).await?;
    let uuid = s.account.uuid.replace('-', "");

    // 1. Desafío del servidor de capas
    let ch: Value = http().get(format!("{API}/v1/auth/challenge")).send().await?.error_for_status()?.json().await?;
    let ts = ch["ts"].as_i64().context("Desafío inválido")?;
    let server_id = ch["serverId"].as_str().context("Desafío inválido")?;

    // 2. Le decimos a Mojang que "entramos" a ese servidor (el token solo viaja a Mojang)
    let res = http()
        .post("https://sessionserver.mojang.com/session/minecraft/join")
        .json(&json!({ "accessToken": s.token, "selectedProfile": uuid, "serverId": server_id }))
        .send()
        .await?;
    if !res.status().is_success() {
        bail!("Mojang no aceptó la sesión ({}). Vuelve a iniciar sesión.", res.status());
    }

    // 3. El servidor de capas confirma con Mojang y guarda la capa
    let res = http()
        .put(format!("{API}/v1/me/cape"))
        .json(&json!({ "name": s.account.name, "ts": ts, "cape": cape }))
        .send()
        .await?;
    let status = res.status();
    let v: Value = res.json().await.unwrap_or(Value::Null);
    if !status.is_success() {
        bail!("{}", v["error"].as_str().unwrap_or("No se pudo cambiar la capa"));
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
    let jar = if enabled && (inst.loader == "fabric" || inst.loader == "quilt") { jar_for(&inst.version) } else { None };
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
    fn versions() {
        assert!(jar_for("26.3").is_some());
        assert!(jar_for("26.3.1").is_some());
        assert!(jar_for("26.31").is_none());
        assert!(jar_for("26.2").is_none());
        assert!(valid_id("rana") && !valid_id("../x") && !valid_id(""));
    }
}
