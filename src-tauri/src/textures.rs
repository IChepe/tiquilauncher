//! Texturas de Minecraft para los íconos de las instancias (bloques, objetos y mobs).
//!
//! Las texturas son de Mojang y NO se incluyen en el launcher: se leen del `client.jar`
//! que el jugador ya descargó para jugar. Si todavía no hay ninguno, se descarga el de
//! la última versión desde los servidores oficiales de Mojang.

use crate::download::{self, DlTask};
use crate::launch;
use anyhow::{Context, Result, anyhow, bail};
use base64::Engine;
use std::collections::HashMap;
use std::io::Read;
use std::path::{Path, PathBuf};
use tauri::AppHandle;

/// El `client.jar` más reciente que ya está en la PC.
fn newest_jar(root: &Path) -> Option<PathBuf> {
    let mut best: Option<(std::time::SystemTime, PathBuf)> = None;
    for entry in std::fs::read_dir(root.join("versions")).ok()?.flatten() {
        let name = entry.file_name().to_string_lossy().into_owned();
        let jar = entry.path().join(format!("{name}.jar"));
        if let Ok(meta) = std::fs::metadata(&jar) {
            let time = meta.modified().unwrap_or(std::time::UNIX_EPOCH);
            if best.as_ref().is_none_or(|(t, _)| time > *t) {
                best = Some((time, jar));
            }
        }
    }
    best.map(|(_, p)| p)
}

pub async fn client_jar(app: &AppHandle, root: &Path) -> Result<PathBuf> {
    if let Some(jar) = newest_jar(root) {
        return Ok(jar);
    }
    let manifest = launch::load_manifest(root).await?;
    let v = launch::load_version_json(root, &manifest.latest.release).await?;
    let jar = root.join("versions").join(&v.id).join(format!("{}.jar", v.id));
    download::download_all(
        app,
        "icons",
        crate::i18n::t("Descargando texturas del juego", "Downloading game textures"),
        vec![DlTask {
            url: v.downloads.client.url.clone(),
            path: jar.clone(),
            sha1: v.downloads.client.sha1.clone(),
            size: v.downloads.client.size,
        }],
    )
    .await?;
    Ok(jar)
}

fn valid_path(p: &str) -> bool {
    !p.is_empty()
        && p.len() < 100
        && !p.contains("..")
        && p.chars().all(|c| c.is_ascii_lowercase() || c.is_ascii_digit() || c == '_' || c == '/')
}

/// Lee texturas (por ejemplo "block/dirt" o "entity/creeper/creeper") y las devuelve
/// como data URL. Las que no existen en esa versión del juego simplemente se omiten.
pub fn read(jar: &Path, paths: &[String]) -> Result<HashMap<String, String>> {
    let file = std::fs::File::open(jar).with_context(|| tr!("No se pudo abrir {}", "Couldn't open {}", jar.display()))?;
    let mut zip = zip::ZipArchive::new(file).context(crate::i18n::t("El archivo del juego está dañado", "The game file is damaged"))?;
    let mut out = HashMap::new();
    for p in paths {
        if !valid_path(p) {
            continue;
        }
        let Ok(mut entry) = zip.by_name(&format!("assets/minecraft/textures/{p}.png")) else {
            continue;
        };
        if entry.size() > 1024 * 1024 {
            continue;
        }
        let mut bytes = Vec::with_capacity(entry.size() as usize);
        entry.read_to_end(&mut bytes)?;
        out.insert(
            p.clone(),
            format!("data:image/png;base64,{}", base64::engine::general_purpose::STANDARD.encode(&bytes)),
        );
    }
    Ok(out)
}

/// Imagen propia elegida por el usuario para usarla como ícono.
pub fn read_image(path: &str) -> Result<String> {
    let lower = path.to_lowercase();
    let mime = match lower.rsplit('.').next() {
        Some("png") => "image/png",
        Some("jpg") | Some("jpeg") => "image/jpeg",
        Some("webp") => "image/webp",
        Some("gif") => "image/gif",
        _ => bail!(crate::i18n::t("Usa una imagen PNG, JPG, WEBP o GIF", "Use a PNG, JPG, WEBP or GIF image")),
    };
    let meta = std::fs::metadata(path).context(crate::i18n::t("No se pudo leer la imagen", "Couldn't read the image"))?;
    if meta.len() > 8 * 1024 * 1024 {
        return Err(anyhow!(crate::i18n::t("La imagen es muy pesada (máximo 8 MB)", "The image is too large (8 MB max)")));
    }
    let bytes = std::fs::read(path)?;
    Ok(format!("data:{mime};base64,{}", base64::engine::general_purpose::STANDARD.encode(&bytes)))
}
