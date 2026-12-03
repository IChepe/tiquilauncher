//! Cargadores de mods (Fabric y Quilt). Ambos publican un "perfil" JSON que
//! se combina con el JSON de la versión vanilla: cambia la clase principal y
//! añade sus librerías y argumentos.

use crate::download::{fetch_json, http};
use crate::mojang::{Arguments, Library};
use anyhow::{Context, Result, anyhow, bail};
use serde::Deserialize;
use serde_json::Value;
use std::path::Path;

#[derive(Debug, Clone, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct LoaderProfile {
    pub main_class: String,
    #[serde(default)]
    pub arguments: Option<Arguments>,
    #[serde(default)]
    pub libraries: Vec<Library>,
}

fn meta_base(loader: &str) -> Result<&'static str> {
    match loader {
        "fabric" => Ok("https://meta.fabricmc.net/v2"),
        "quilt" => Ok("https://meta.quiltmc.org/v3"),
        other => bail!("Cargador no soportado: {other}"),
    }
}

pub fn display_name(loader: &str) -> &str {
    match loader {
        "fabric" => "Fabric",
        "quilt" => "Quilt",
        _ => "Vanilla",
    }
}

/// Última versión estable del cargador para una versión de Minecraft.
pub async fn latest_version(loader: &str, mc: &str) -> Result<String> {
    let url = format!("{}/versions/loader/{mc}", meta_base(loader)?);
    let list: Vec<Value> = fetch_json(&url).await?;
    let pick = list
        .iter()
        .find(|e| match loader {
            "fabric" => e["loader"]["stable"].as_bool() == Some(true),
            _ => !e["loader"]["version"].as_str().unwrap_or("").contains("beta"),
        })
        .or_else(|| list.first())
        .ok_or_else(|| anyhow!("{} todavía no soporta Minecraft {mc}", display_name(loader)))?;
    pick["loader"]["version"]
        .as_str()
        .map(String::from)
        .ok_or_else(|| anyhow!("Respuesta inválida de {}", display_name(loader)))
}

pub async fn load_profile(root: &Path, loader: &str, mc: &str, version: &str) -> Result<LoaderProfile> {
    let cache = root.join("versions").join(format!("{loader}-{mc}-{version}.json"));
    if let Ok(bytes) = tokio::fs::read(&cache).await {
        if let Ok(p) = serde_json::from_slice(&bytes) {
            return Ok(p);
        }
    }
    let url = format!("{}/versions/loader/{mc}/{version}/profile/json", meta_base(loader)?);
    let bytes = http().get(&url).send().await?.error_for_status()?.bytes().await?;
    let profile: LoaderProfile = serde_json::from_slice(&bytes)
        .with_context(|| format!("Perfil de {} inválido", display_name(loader)))?;
    if let Some(parent) = cache.parent() {
        tokio::fs::create_dir_all(parent).await?;
    }
    tokio::fs::write(&cache, &bytes).await?;
    Ok(profile)
}
