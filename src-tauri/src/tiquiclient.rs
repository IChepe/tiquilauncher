//! TiquiClient: instancia de Fabric con el mod TiquiClient (`mod/tiquiclient`) integrado.
//!
//! - El jar va dentro del launcher (como TiquiCapes) y se copia a `mods/` antes de jugar.
//! - Fabric API (lo necesita el mod) y los mods de rendimiento del módulo "FPS Boost"
//!   (Sodium, Lithium, FerriteCore, EntityCulling) se descargan de Modrinth: no se
//!   redistribuyen. Modrinth elige la versión exacta para la versión de Minecraft.

use crate::download;
use crate::instances::Instance;
use anyhow::Result;
use std::path::Path;
use tauri::AppHandle;

pub const ID: &str = "tiquiclient";
const MOD_FILE: &str = "tiquiclient.jar";
const MOD_JARS: &[(&str, &[u8])] = &[
    ("1.21.11", include_bytes!("../mods/tiquiclient-1.21.11.jar")),
    ("1.20.1", include_bytes!("../mods/tiquiclient-1.20.1.jar")),
    ("1.16.5", include_bytes!("../mods/tiquiclient-1.16.5.jar")),
    ("1.8.9", include_bytes!("../mods/tiquiclient-1.8.9.jar")),
];

/// Fabric API: el mod no arranca sin él. Se reinstala si falta.
/// En la 1.8.9 no se usa y tampoco existen los mods de FPS Boost.
fn required(version: &str) -> &'static [&'static str] {
    match version {
        "1.8.9" => &[],
        _ => &["fabric-api"],
    }
}
/// FPS Boost: se instalan una sola vez (el usuario puede quitarlos después si quiere).
fn performance(version: &str) -> &'static [&'static str] {
    match version {
        "1.8.9" => &[],
        _ => &["sodium", "lithium", "ferrite-core", "entityculling"],
    }
}
/// Marca de que los mods de rendimiento ya se instalaron en esta instancia.
const SETUP_MARK: &str = ".tiquiclient-setup";

pub fn supported_versions() -> Vec<String> {
    MOD_JARS.iter().map(|(v, _)| v.to_string()).collect()
}

pub fn is_supported(version: &str) -> bool {
    MOD_JARS.iter().any(|(v, _)| *v == version)
}

pub fn is_client(inst: &Instance) -> bool {
    inst.client.as_deref() == Some(ID)
}

/// Para ocultar el mod de la lista de mods de la instancia (lo maneja el launcher).
pub fn is_mod_file(file: &str) -> bool {
    file == MOD_FILE || file == format!("{MOD_FILE}.disabled")
}

/// Antes de jugar: pone el jar de TiquiClient y los mods que necesita.
pub async fn sync(app: &AppHandle, root: &Path, inst: &Instance, game_dir: &Path) -> Result<()> {
    if !is_client(inst) {
        return Ok(());
    }
    let Some((_, bytes)) = MOD_JARS.iter().find(|(v, _)| *v == inst.version) else {
        anyhow::bail!(crate::i18n::t(
            "TiquiClient no está disponible para esta versión de Minecraft",
            "TiquiClient isn't available for this Minecraft version"
        ));
    };
    let mods = game_dir.join("mods");
    std::fs::create_dir_all(&mods)?;
    let target = mods.join(MOD_FILE);
    if std::fs::read(&target).ok().as_deref() != Some(*bytes) {
        std::fs::write(&target, bytes)?;
    }

    let installed: Vec<String> = crate::modrinth::list_content(root, &inst.id, "mod")?
        .into_iter()
        .filter_map(|m| m.project_id)
        .collect();
    let first_time = !game_dir.join(SETUP_MARK).exists();
    let mut todo: Vec<&str> = Vec::new();
    for slug in required(&inst.version) {
        if !has_project(&installed, slug).await {
            todo.push(slug);
        }
    }
    if first_time {
        for slug in performance(&inst.version) {
            if !has_project(&installed, slug).await {
                todo.push(slug);
            }
        }
    }
    let total = todo.len() as u64;
    for (i, slug) in todo.iter().enumerate() {
        download::emit_progress(
            app,
            &inst.id,
            crate::i18n::t("Instalando mods de TiquiClient", "Installing TiquiClient mods"),
            i as u64,
            total,
        );
        crate::modrinth::install(app, root, inst, slug, "mod", None).await?;
    }
    if first_time {
        std::fs::write(game_dir.join(SETUP_MARK), b"1")?;
    }
    Ok(())
}

/// El índice guarda el id del proyecto de Modrinth, no el slug: se compara con el id.
async fn has_project(installed: &[String], slug: &str) -> bool {
    if installed.iter().any(|p| p == slug) {
        return true;
    }
    match project_id(slug).await {
        Some(id) => installed.iter().any(|p| *p == id),
        None => false,
    }
}

async fn project_id(slug: &str) -> Option<String> {
    let v: serde_json::Value = download::fetch_json(&format!("https://api.modrinth.com/v2/project/{slug}")).await.ok()?;
    v["id"].as_str().map(String::from)
}
