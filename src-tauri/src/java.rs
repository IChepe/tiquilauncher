//! Descarga automática del Java que pide cada versión, usando los runtimes oficiales de Mojang.

use crate::download::{self, DlTask, fetch_json};
use anyhow::{Context, Result, anyhow};
use serde_json::Value;
use std::path::{Path, PathBuf};
use tauri::AppHandle;

const RUNTIME_INDEX: &str = "https://piston-meta.mojang.com/v1/products/java-runtime/2ec0cc96c44e5a76b9c8b7c39df7210883d12871/all.json";

fn platform_key() -> &'static str {
    match (std::env::consts::OS, std::env::consts::ARCH) {
        ("windows", "x86_64") => "windows-x64",
        ("windows", "aarch64") => "windows-arm64",
        ("windows", _) => "windows-x86",
        ("macos", "aarch64") => "mac-os-arm64",
        ("macos", _) => "mac-os",
        ("linux", "x86") => "linux-i386",
        _ => "linux",
    }
}

fn find_java(dir: &Path) -> Option<PathBuf> {
    // javaw.exe no abre una ventana de consola en Windows.
    let exe = if cfg!(windows) { "javaw.exe" } else { "java" };
    [
        dir.join("bin").join(exe),
        dir.join("jre.bundle/Contents/Home/bin").join(exe),
    ]
    .into_iter()
    .find(|p| p.exists())
}

/// Devuelve la ruta al ejecutable de Java para `component` (por ejemplo `java-runtime-delta`),
/// descargándolo la primera vez.
pub async fn ensure_runtime(app: &AppHandle, root: &Path, instance: &str, component: &str) -> Result<PathBuf> {
    let dir = root.join("runtime").join(component);
    let marker = dir.join(".tiqui-complete");
    if marker.exists() {
        if let Some(exe) = find_java(&dir) {
            return Ok(exe);
        }
    }

    download::emit_progress(app, instance, crate::i18n::t("Buscando Java", "Looking for Java"), 0, 0);
    let index: Value = fetch_json(RUNTIME_INDEX).await?;
    let manifest_url = index[platform_key()][component][0]["manifest"]["url"]
        .as_str()
        .ok_or_else(|| anyhow!(tr!("Mojang no ofrece Java '{component}' para {}", "Mojang doesn't offer Java '{component}' for {}", platform_key())))?
        .to_string();
    let manifest: Value = fetch_json(&manifest_url).await?;
    let files = manifest["files"]
        .as_object()
        .ok_or_else(|| anyhow!(crate::i18n::t("Manifiesto de Java inválido", "Invalid Java manifest")))?;

    let mut tasks = Vec::new();
    #[cfg(unix)]
    let mut executables = Vec::new();
    #[cfg(unix)]
    let mut links = Vec::new();

    for (name, f) in files {
        let path = dir.join(name);
        match f["type"].as_str() {
            Some("directory") => tokio::fs::create_dir_all(&path).await?,
            Some("file") => {
                let raw = &f["downloads"]["raw"];
                let Some(url) = raw["url"].as_str() else { continue };
                tasks.push(DlTask {
                    url: url.to_string(),
                    path: path.clone(),
                    sha1: raw["sha1"].as_str().map(String::from),
                    size: raw["size"].as_u64(),
                });
                #[cfg(unix)]
                if f["executable"].as_bool() == Some(true) {
                    executables.push(path);
                }
            }
            #[cfg(unix)]
            Some("link") => {
                if let Some(target) = f["target"].as_str() {
                    links.push((path, target.to_string()));
                }
            }
            _ => {}
        }
    }

    download::download_all(app, instance, crate::i18n::t("Descargando Java", "Downloading Java"), tasks).await?;

    #[cfg(unix)]
    {
        use std::os::unix::fs::PermissionsExt;
        for p in executables {
            let _ = std::fs::set_permissions(&p, std::fs::Permissions::from_mode(0o755));
        }
        for (p, target) in links {
            let _ = std::fs::remove_file(&p);
            let _ = std::os::unix::fs::symlink(target, &p);
        }
    }

    tokio::fs::write(&marker, component).await?;
    find_java(&dir).with_context(|| tr!("No se encontró Java dentro de {}", "Java wasn't found inside {}", dir.display()))
}
