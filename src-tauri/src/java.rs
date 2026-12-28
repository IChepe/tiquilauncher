//! Descarga automática del Java que pide cada versión, usando los runtimes oficiales de Mojang.

use crate::download::{self, DlTask, fetch_json};
use anyhow::{Context, Result, anyhow, bail};
use serde_json::Value;
use std::path::{Path, PathBuf};
use tauri::AppHandle;

const RUNTIME_INDEX: &str = "https://piston-meta.mojang.com/v1/products/java-runtime/2ec0cc96c44e5a76b9c8b7c39df7210883d12871/all.json";

/// Separa los argumentos como en una terminal: por espacios, respetando las comillas dobles.
pub fn split_args(text: &str) -> Vec<String> {
    let (mut out, mut cur, mut quoted, mut any) = (Vec::new(), String::new(), false, false);
    for c in text.chars() {
        match c {
            '"' => {
                quoted = !quoted;
                any = true;
            }
            c if c.is_whitespace() && !quoted => {
                if any {
                    out.push(std::mem::take(&mut cur));
                }
                any = false;
            }
            c => {
                cur.push(c);
                any = true;
            }
        }
    }
    if any {
        out.push(cur);
    }
    out
}

/// Revisa los argumentos que escribió el usuario, para avisar al guardar y no cuando el juego no abre.
pub fn check_args(text: &str) -> Result<()> {
    if text.len() > 4000 {
        bail!(crate::i18n::t("Son demasiados argumentos de Java", "Too many Java arguments"));
    }
    if text.matches('"').count() % 2 != 0 {
        bail!(crate::i18n::t("Falta cerrar unas comillas en los argumentos de Java", "There's an unclosed quote in the Java arguments"));
    }
    for a in split_args(text) {
        if !a.starts_with('-') {
            bail!(tr!("\"{a}\" no es un argumento de Java: todos empiezan con un guion (-)", "\"{a}\" isn't a Java argument: they all start with a dash (-)"));
        }
        // Esto lo arma el launcher: cambiarlo impide que el juego abra.
        if ["-cp", "-classpath", "--class-path", "-jar", "-p", "--module-path", "-m", "--module"].contains(&a.split('=').next().unwrap_or("")) {
            bail!(tr!("\"{a}\" lo pone el launcher y no se puede cambiar", "\"{a}\" is set by the launcher and can't be changed"));
        }
    }
    Ok(())
}

/// Revisa la ruta de Java que escribió el usuario.
pub fn check_path(path: &str) -> Result<()> {
    if path.starts_with('-') {
        bail!(crate::i18n::t("Eso es un argumento de Java, no una ruta: escríbelo en «Argumentos de Java»", "That's a Java argument, not a path: write it under “Java arguments”"));
    }
    if !Path::new(path).is_file() {
        bail!(tr!("No existe el archivo {path}. Tiene que ser la ruta completa hasta {}", "The file {path} doesn't exist. It has to be the full path to {}", if cfg!(windows) { "javaw.exe" } else { "java" }));
    }
    Ok(())
}

/// ¿El usuario eligió su recolector de basura? (-XX:+UseZGC, -XX:+UseShenandoahGC…)
fn chosen_gc(user: &[String]) -> Option<&str> {
    user.iter().rev().find_map(|a| a.strip_prefix("-XX:+Use")?.strip_suffix("GC"))
}

/// Memoria, recolector de basura y los argumentos del usuario, que mandan sobre los del launcher.
pub fn memory_args(ram_mb: u32, user: &[String]) -> Vec<String> {
    let mut out = Vec::new();
    if !user.iter().any(|a| a.starts_with("-Xmx") || a.starts_with("-XX:MaxRAMPercentage")) {
        out.push(format!("-Xmx{ram_mb}M"));
    }
    out.push("-XX:+UnlockExperimentalVMOptions".into());
    // Java no arranca con dos recolectores a la vez: el nuestro (G1) solo va si no eligió otro.
    if matches!(chosen_gc(user), None | Some("G1")) {
        out.extend(["-XX:+UseG1GC", "-XX:G1NewSizePercent=20", "-XX:G1ReservePercent=20", "-XX:MaxGCPauseMillis=50", "-XX:G1HeapRegionSize=32M"].map(String::from));
    }
    out.extend(user.iter().cloned());
    out
}

/// ZGC y Shenandoah no existen en el Java 8 que usan las versiones viejas: se avisa antes de abrir el juego.
pub fn check_gc(component: &str, user: &[String]) -> Result<()> {
    if let (Some(gc @ ("Z" | "Shenandoah")), "jre-legacy") = (chosen_gc(user), component) {
        bail!(tr!(
            "Esta versión de Minecraft usa Java 8, que no tiene {gc}GC. Quita -XX:+Use{gc}GC en los ajustes de la instancia, o úsalo desde Minecraft 1.17",
            "This Minecraft version uses Java 8, which doesn't have {gc}GC. Remove -XX:+Use{gc}GC in the instance settings, or use it from Minecraft 1.17"
        ));
    }
    Ok(())
}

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

#[cfg(test)]
mod tests {
    use super::*;

    fn args(ram: u32, s: &str) -> String {
        memory_args(ram, &split_args(s)).join(" ")
    }

    #[test]
    fn separa_argumentos() {
        assert_eq!(split_args("  -Xmx5G   -XX:+UseZGC\n"), ["-Xmx5G", "-XX:+UseZGC"]);
        assert_eq!(split_args(r#"-Da="con espacio" -Db"#), ["-Da=con espacio", "-Db"]);
        assert!(split_args("  ").is_empty());
    }

    #[test]
    fn los_del_usuario_mandan() {
        assert!(args(4096, "").starts_with("-Xmx4096M ") && args(4096, "").contains("UseG1GC"));
        // El caso que reportaron: no puede quedar G1 junto con ZGC, ni dos -Xmx.
        let z = args(4096, "-Xmx5G -XX:+UseZGC");
        assert_eq!(z, "-XX:+UnlockExperimentalVMOptions -Xmx5G -XX:+UseZGC");
        assert!(args(8192, "-XX:+UseZGC").starts_with("-Xmx8192M ") && !args(8192, "-XX:+UseZGC").contains("G1"));
        assert!(args(1024, "-XX:+UseStringDeduplication").contains("UseG1GC"));
    }

    #[test]
    fn avisa_antes_de_jugar() {
        assert!(check_args("-Xmx5G -XX:+UseZGC").is_ok() && check_args("").is_ok());
        for malo in ["Xmx5G", "-Xmx5G hola", "-cp x", "-jar", "-Da=\"x"] {
            assert!(check_args(malo).is_err(), "{malo}");
        }
        assert!(check_path("-XX:+UseZGC").is_err() && check_path("C:/no/existe/javaw.exe").is_err());
        let z = split_args("-XX:+UseZGC");
        assert!(check_gc("jre-legacy", &z).is_err() && check_gc("java-runtime-delta", &z).is_ok() && check_gc("jre-legacy", &[]).is_ok());
    }
}
