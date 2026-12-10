//! Instancias (cada una con su propia carpeta de juego) y ajustes del launcher.

use anyhow::{Context, Result, bail};
use serde::{Deserialize, Serialize};
use std::path::{Path, PathBuf};
use std::time::{SystemTime, UNIX_EPOCH};

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct Instance {
    pub id: String,
    pub name: String,
    pub version: String,
    #[serde(default = "vanilla")]
    pub loader: String,
    pub created: u64,
    #[serde(default)]
    pub last_played: Option<u64>,
    #[serde(default)]
    pub accent: u32,
    /// Versión del cargador de mods (Fabric/Quilt).
    #[serde(default)]
    pub loader_version: Option<String>,
    /// Ícono (por ejemplo, el de un modpack de Modrinth).
    #[serde(default)]
    pub icon_url: Option<String>,
    /// Ícono elegido por el usuario (bloque, objeto, cabeza de mob o imagen propia), como PNG en data URL.
    #[serde(default)]
    pub icon_data: Option<String>,
    /// Cliente integrado: "tiquiclient" = Fabric con el mod TiquiClient y FPS Boost.
    #[serde(default)]
    pub client: Option<String>,
}

fn vanilla() -> String {
    "vanilla".into()
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase", default)]
pub struct Settings {
    pub ram_mb: u32,
    pub java_path: Option<String>,
    pub show_snapshots: bool,
    /// bosque | carreta | tricolor | arenal
    pub theme: String,
    /// Animaciones de los banners (rana, lava, sol, bandera). Se pueden apagar.
    pub animations: bool,
    /// Instalar el mod TiquiCapes en instancias con mods para ver las capas de TiquiLauncher.
    pub capes: bool,
    /// Estilo del botón Jugar: tiqui | minecraft
    pub play_style: String,
    /// "es" | "en", o "" para usar el idioma del sistema.
    pub language: String,
}

impl Default for Settings {
    fn default() -> Self {
        Self {
            ram_mb: 4096,
            java_path: None,
            show_snapshots: false,
            theme: "bosque".into(),
            animations: true,
            capes: true,
            play_style: "tiqui".into(),
            language: String::new(),
        }
    }
}

pub fn now() -> u64 {
    SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|d| d.as_millis() as u64)
        .unwrap_or(0)
}

fn instances_dir(root: &Path) -> PathBuf {
    root.join("instances")
}

/// Evita que un id manipulado salga de la carpeta de instancias.
fn check_id(id: &str) -> Result<()> {
    if id.is_empty() || !id.chars().all(|c| c.is_ascii_alphanumeric() || c == '-') {
        bail!(crate::i18n::t("Id de instancia inválido", "Invalid instance id"));
    }
    Ok(())
}

pub fn instance_dir(root: &Path, id: &str) -> Result<PathBuf> {
    check_id(id)?;
    Ok(instances_dir(root).join(id))
}

pub fn list(root: &Path) -> Result<Vec<Instance>> {
    let mut out = Vec::new();
    let Ok(entries) = std::fs::read_dir(instances_dir(root)) else {
        return Ok(out);
    };
    for entry in entries.flatten() {
        let file = entry.path().join("instance.json");
        if let Ok(bytes) = std::fs::read(&file) {
            if let Ok(inst) = serde_json::from_slice::<Instance>(&bytes) {
                out.push(inst);
            }
        }
    }
    out.sort_by_key(|i| std::cmp::Reverse(i.last_played.unwrap_or(i.created)));
    Ok(out)
}

pub fn get(root: &Path, id: &str) -> Result<Instance> {
    let file = instance_dir(root, id)?.join("instance.json");
    let bytes = std::fs::read(&file).context(crate::i18n::t("La instancia no existe", "The instance doesn't exist"))?;
    Ok(serde_json::from_slice(&bytes)?)
}

pub fn save(root: &Path, inst: &Instance) -> Result<()> {
    let dir = instance_dir(root, &inst.id)?;
    std::fs::create_dir_all(&dir)?;
    std::fs::write(dir.join("instance.json"), serde_json::to_vec_pretty(inst)?)?;
    Ok(())
}

pub fn create(
    root: &Path,
    name: &str,
    version: &str,
    loader: &str,
    loader_version: Option<String>,
    icon_url: Option<String>,
) -> Result<Instance> {
    let name = name.trim();
    if name.is_empty() || name.chars().count() > 40 {
        bail!(crate::i18n::t("El nombre debe tener entre 1 y 40 caracteres", "The name must be between 1 and 40 characters"));
    }
    let slug: String = name
        .to_lowercase()
        .chars()
        .map(|c| if c.is_ascii_alphanumeric() { c } else { '-' })
        .collect::<String>()
        .split('-')
        .filter(|s| !s.is_empty())
        .collect::<Vec<_>>()
        .join("-");
    let created = now();
    let id = format!("{}-{:x}", if slug.is_empty() { "instancia" } else { &slug }, created);
    let inst = Instance {
        id,
        name: name.to_string(),
        version: version.to_string(),
        loader: loader.to_string(),
        created,
        last_played: None,
        accent: (created % 4) as u32,
        loader_version,
        icon_url,
        icon_data: None,
        client: None,
    };
    save(root, &inst)?;
    Ok(inst)
}

pub fn delete(root: &Path, id: &str) -> Result<()> {
    let dir = instance_dir(root, id)?;
    if dir.exists() {
        std::fs::remove_dir_all(&dir)?;
    }
    Ok(())
}

pub fn load_settings(root: &Path) -> Settings {
    std::fs::read(root.join("settings.json"))
        .ok()
        .and_then(|b| serde_json::from_slice(&b).ok())
        .unwrap_or_default()
}

pub fn save_settings(root: &Path, s: &Settings) -> Result<()> {
    if !["bosque", "carreta", "tricolor", "arenal"].contains(&s.theme.as_str()) {
        bail!(crate::i18n::t("Tema desconocido", "Unknown theme"));
    }
    if !(1024..=65536).contains(&s.ram_mb) {
        bail!(crate::i18n::t("La RAM debe estar entre 1 y 64 GB", "RAM must be between 1 and 64 GB"));
    }
    std::fs::create_dir_all(root)?;
    std::fs::write(root.join("settings.json"), serde_json::to_vec_pretty(s)?)?;
    Ok(())
}
