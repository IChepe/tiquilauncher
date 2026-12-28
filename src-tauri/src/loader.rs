//! Cargadores de mods.
//!
//! - Fabric y Quilt publican un "perfil" JSON que se combina con el JSON de la versión vanilla:
//!   cambia la clase principal y añade sus librerías y argumentos.
//! - Forge y NeoForge traen ese perfil dentro de su instalador (`version.json`), pero además
//!   tienen que parchear el juego: se ejecuta su instalador oficial sin interfaz
//!   (`--installClient`) sobre la carpeta del launcher, que tiene el mismo formato que .minecraft.

use crate::download::{fetch_json, http};
use crate::mojang::{maven_path, Arguments, Library};
use anyhow::{Context, Result, anyhow, bail};
use serde::{Deserialize, Serialize};
use serde_json::Value;
use std::io::Read;
use std::path::{Path, PathBuf};

const FORGE_MAVEN: &str = "https://maven.minecraftforge.net/net/minecraftforge/forge";
const FORGE_PROMOS: &str = "https://files.minecraftforge.net/net/minecraftforge/forge/promotions_slim.json";
const NEOFORGE_MAVEN: &str = "https://maven.neoforged.net/releases/net/neoforged/neoforge";

/// ¿Se instala con el instalador oficial (Forge, NeoForge)?
pub fn uses_installer(loader: &str) -> bool {
    matches!(loader, "forge" | "neoforge")
}

#[derive(Debug, Clone, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct LoaderProfile {
    pub main_class: String,
    #[serde(default)]
    pub arguments: Option<Arguments>,
    #[serde(default)]
    pub libraries: Vec<Library>,
}

/// Fabric oficial empieza en la 1.14; para las anteriores (1.8.9…) está Legacy Fabric, con el mismo formato.
pub fn is_legacy_fabric(loader: &str, mc: &str) -> bool {
    loader == "fabric"
        && mc
            .strip_prefix("1.")
            .and_then(|r| r.split('.').next())
            .and_then(|n| n.parse::<u32>().ok())
            .is_some_and(|n| n < 14)
}

fn meta_base(loader: &str, mc: &str) -> Result<&'static str> {
    match loader {
        "fabric" if is_legacy_fabric(loader, mc) => Ok("https://meta.legacyfabric.net/v2"),
        "fabric" => Ok("https://meta.fabricmc.net/v2"),
        "quilt" => Ok("https://meta.quiltmc.org/v3"),
        other => bail!(tr!("Cargador no soportado: {other}", "Unsupported mod loader: {other}")),
    }
}

pub fn display_name(loader: &str) -> &str {
    match loader {
        "fabric" => "Fabric",
        "quilt" => "Quilt",
        "forge" => "Forge",
        "neoforge" => "NeoForge",
        _ => "Vanilla",
    }
}

/// "1.12.2" → [1, 12, 2]; None si no es una versión final (snapshots, pre, rc).
fn release_parts(mc: &str) -> Option<Vec<u32>> {
    mc.split('.').map(|p| p.parse().ok()).collect()
}

/// Los instaladores de Forge anteriores a la 1.12.2 no se pueden usar sin ventana.
fn forge_installable(mc: &str) -> bool {
    release_parts(mc).is_some_and(|v| v >= vec![1, 12, 2])
}

/// Versiones de Minecraft para las que existe de verdad cada cargador, según su propio servidor.
/// `all` es la lista de Mojang. Se consulta una vez por sesión.
pub async fn supported_versions(loader: &str, all: &[String]) -> Result<Vec<String>> {
    static CACHE: std::sync::OnceLock<tokio::sync::Mutex<std::collections::HashMap<String, std::collections::HashSet<String>>>> = std::sync::OnceLock::new();
    if loader == "vanilla" {
        return Ok(all.to_vec());
    }
    let mut cache = CACHE.get_or_init(Default::default).lock().await;
    // Forge y NeoForge: "existe" se decide contra la lista de Mojang, no contra nombres propios.
    let known = match cache.get(loader) {
        Some(k) => k,
        None => {
            let list: Vec<String> = match loader {
                "fabric" => {
                    let (new, old) = tokio::try_join!(game_versions("https://meta.fabricmc.net/v2"), game_versions("https://meta.legacyfabric.net/v2"))?;
                    let new = new.into_iter().filter(|v| !is_legacy_fabric(loader, v));
                    new.chain(old.into_iter().filter(|v| is_legacy_fabric(loader, v))).collect()
                }
                "quilt" => game_versions("https://meta.quiltmc.org/v3").await?,
                "forge" => {
                    let promos: Value = fetch_json(FORGE_PROMOS).await?;
                    let keys = promos["promos"].as_object().map(|o| o.keys().cloned().collect::<Vec<_>>()).unwrap_or_default();
                    keys.iter().filter_map(|k| k.strip_suffix("-recommended").or(k.strip_suffix("-latest"))).filter(|v| forge_installable(v)).map(String::from).collect()
                }
                "neoforge" => neoforge_versions().await?,
                other => bail!(tr!("Cargador no soportado: {other}", "Unsupported mod loader: {other}")),
            };
            if list.is_empty() {
                bail!(tr!("Respuesta inválida de {}", "Invalid response from {}", display_name(loader)));
            }
            cache.entry(loader.to_string()).or_insert(list.into_iter().collect())
        }
    };
    Ok(all
        .iter()
        .filter(|mc| match loader {
            "neoforge" => {
                let prefix = neoforge_prefix(mc);
                known.iter().any(|v| v.starts_with(&prefix))
            }
            _ => known.contains(mc.as_str()),
        })
        .cloned()
        .collect())
}

async fn game_versions(meta: &str) -> Result<Vec<String>> {
    let list: Vec<Value> = fetch_json(&format!("{meta}/versions/game")).await?;
    Ok(list.iter().filter_map(|v| v["version"].as_str()).map(String::from).collect())
}

/// Última versión estable del cargador para una versión de Minecraft.
pub async fn latest_version(loader: &str, mc: &str) -> Result<String> {
    match loader {
        "forge" => return forge_latest(mc).await,
        "neoforge" => return neoforge_latest(mc).await,
        _ => {}
    }
    let url = format!("{}/versions/loader/{mc}", meta_base(loader, mc)?);
    let res = http().get(&url).send().await?;
    // Fabric responde 400 o 404 cuando no existe para esa versión: se explica en vez de enseñar el error HTTP.
    let list: Vec<Value> = match res.status().as_u16() {
        400 | 404 => vec![],
        _ => res.error_for_status()?.json().await?,
    };
    if loader == "quilt" {
        // Quilt manda la lista sin ordenar y a veces le falta el perfil de la más nueva:
        // se toma la estable más nueva que sí lo tenga.
        for v in stable_versions(&list).into_iter().take(4) {
            let url = format!("{}/versions/loader/{mc}/{v}/profile/json", meta_base(loader, mc)?);
            if http().get(&url).send().await.is_ok_and(|r| r.status().is_success()) {
                return Ok(v);
            }
        }
    }
    let pick = list
        .iter()
        .find(|e| e["loader"]["stable"].as_bool() == Some(true))
        .or_else(|| list.first())
        .ok_or_else(|| anyhow!(tr!("{} todavía no soporta Minecraft {mc}", "{} doesn't support Minecraft {mc} yet", display_name(loader))))?;
    pick["loader"]["version"]
        .as_str()
        .map(String::from)
        .ok_or_else(|| anyhow!(tr!("Respuesta inválida de {}", "Invalid response from {}", display_name(loader))))
}

pub async fn load_profile(root: &Path, loader: &str, mc: &str, version: &str) -> Result<LoaderProfile> {
    let cache = root.join("versions").join(format!("{loader}-{mc}-{version}.json"));
    if let Ok(bytes) = tokio::fs::read(&cache).await {
        if let Ok(p) = serde_json::from_slice(&bytes) {
            return Ok(p);
        }
    }
    if uses_installer(loader) {
        // Se guarda al instalar (ver `ensure_installed`).
        bail!(tr!("{} no está instalado para Minecraft {mc}", "{} isn't installed for Minecraft {mc}", display_name(loader)));
    }
    let url = format!("{}/versions/loader/{mc}/{version}/profile/json", meta_base(loader, mc)?);
    let bytes = http().get(&url).send().await?.error_for_status()?.bytes().await?;
    let profile: LoaderProfile = serde_json::from_slice(&bytes)
        .with_context(|| tr!("Perfil de {} inválido", "Invalid {} profile", display_name(loader)))?;
    if let Some(parent) = cache.parent() {
        tokio::fs::create_dir_all(parent).await?;
    }
    tokio::fs::write(&cache, &bytes).await?;
    Ok(profile)
}

// ---------- Forge y NeoForge ----------

/// Versiones numéricas comparables ("66.1.9" → [66, 1, 9]).
fn numeric(v: &str) -> Vec<u64> {
    v.split(|c: char| !c.is_ascii_digit()).filter(|p| !p.is_empty()).filter_map(|p| p.parse().ok()).collect()
}

/// Versiones estables de una lista de cargadores (sin betas ni prelanzamientos), de la más nueva a la más vieja.
fn stable_versions(list: &[Value]) -> Vec<String> {
    let mut out: Vec<String> =
        list.iter().filter_map(|e| e["loader"]["version"].as_str()).filter(|v| !v.contains('-')).map(String::from).collect();
    out.sort_by_key(|v| std::cmp::Reverse(numeric(v)));
    out
}

/// Forge: la recomendada de la versión de Minecraft, o la más nueva.
async fn forge_latest(mc: &str) -> Result<String> {
    if !forge_installable(mc) {
        bail!(tr!("TiquiLauncher usa Forge desde Minecraft 1.12.2", "TiquiLauncher supports Forge from Minecraft 1.12.2"));
    }
    let promos: Value = fetch_json(FORGE_PROMOS).await?;
    let p = &promos["promos"];
    p[format!("{mc}-recommended")]
        .as_str()
        .or_else(|| p[format!("{mc}-latest")].as_str())
        .map(String::from)
        .ok_or_else(|| anyhow!(tr!("Forge todavía no soporta Minecraft {mc}", "Forge doesn't support Minecraft {mc} yet")))
}

/// Prefijo de las versiones de NeoForge para una versión de Minecraft:
/// 1.21.1 → "21.1.", 1.21 → "21.0.", 26.3 → "26.3.0.", 26.3.1 → "26.3.1.".
pub fn neoforge_prefix(mc: &str) -> String {
    match mc.strip_prefix("1.") {
        Some(rest) => {
            let mut parts = rest.split('.');
            let major = parts.next().unwrap_or("0");
            let minor = parts.next().unwrap_or("0");
            format!("{major}.{minor}.")
        }
        None if mc.matches('.').count() == 1 => format!("{mc}.0."),
        None => format!("{mc}."),
    }
}

/// Todas las versiones publicadas de NeoForge.
async fn neoforge_versions() -> Result<Vec<String>> {
    let xml = http()
        .get(format!("{NEOFORGE_MAVEN}/maven-metadata.xml"))
        .send()
        .await?
        .error_for_status()?
        .text()
        .await?;
    Ok(xml.split("<version>").skip(1).filter_map(|p| p.split("</version>").next()).map(String::from).collect())
}

/// NeoForge: la versión estable más nueva para esa versión de Minecraft (o la beta si no hay).
async fn neoforge_latest(mc: &str) -> Result<String> {
    let prefix = neoforge_prefix(mc);
    let mut versions = neoforge_versions().await?;
    versions.retain(|v| v.starts_with(&prefix));
    versions.sort_by_key(|v| (!v.contains("beta") && !v.contains("alpha"), numeric(v)));
    versions
        .last()
        .map(|v| v.to_string())
        .ok_or_else(|| anyhow!(tr!("NeoForge todavía no soporta Minecraft {mc}", "NeoForge doesn't support Minecraft {mc} yet")))
}

fn installer_url(loader: &str, mc: &str, version: &str) -> Result<String> {
    Ok(match loader {
        "forge" => format!("{FORGE_MAVEN}/{mc}-{version}/forge-{mc}-{version}-installer.jar"),
        "neoforge" => format!("{NEOFORGE_MAVEN}/{version}/neoforge-{version}-installer.jar"),
        other => bail!(tr!("Cargador sin instalador: {other}", "Mod loader without an installer: {other}")),
    })
}

/// Qué dejó el instalador: si falta algo, se vuelve a instalar.
#[derive(Serialize, Deserialize)]
struct Installed {
    files: Vec<PathBuf>,
}

fn read_entry(zip: &mut zip::ZipArchive<std::fs::File>, name: &str) -> Result<Vec<u8>> {
    let mut f = zip.by_name(name).with_context(|| tr!("El instalador no tiene {name}", "The installer doesn't contain {name}"))?;
    let mut out = Vec::new();
    f.read_to_end(&mut out)?;
    Ok(out)
}

/// "[grupo:artefacto:versión:clasificador]" → ruta dentro de libraries.
fn data_artifact(v: &Value) -> Option<String> {
    let s = v["client"].as_str()?;
    maven_path(s.strip_prefix('[')?.strip_suffix(']')?)
}

/// Instala Forge/NeoForge si hace falta (descarga el instalador oficial y lo ejecuta).
pub async fn ensure_installed(
    app: &tauri::AppHandle,
    instance: &str,
    root: &Path,
    loader: &str,
    mc: &str,
    version: &str,
    java: &Path,
) -> Result<()> {
    let name = display_name(loader);
    let marker = root.join("versions").join(format!("{loader}-{mc}-{version}.installed"));
    let profile_path = root.join("versions").join(format!("{loader}-{mc}-{version}.json"));
    if let Ok(bytes) = tokio::fs::read(&marker).await {
        if let Ok(done) = serde_json::from_slice::<Installed>(&bytes) {
            if profile_path.exists() && done.files.iter().all(|f| f.exists()) {
                return Ok(());
            }
        }
    }

    crate::download::emit_progress(app, instance, &format!("Descargando {name}"), 0, 0);
    let dir = root.join("cache").join("installers");
    tokio::fs::create_dir_all(&dir).await?;
    let jar = dir.join(format!("{loader}-{mc}-{version}-installer.jar"));
    if !jar.exists() {
        let url = installer_url(loader, mc, version)?;
        let res = http().get(&url).send().await?;
        if res.status() == reqwest::StatusCode::NOT_FOUND {
            bail!(tr!("{name} {version} no existe para Minecraft {mc}", "{name} {version} doesn't exist for Minecraft {mc}"));
        }
        let bytes = res.error_for_status()?.bytes().await?;
        // El .sha1 de Maven, si está.
        if let Ok(r) = http().get(format!("{url}.sha1")).send().await {
            if r.status().is_success() {
                let expected = r.text().await.unwrap_or_default();
                let expected = expected.split_whitespace().next().unwrap_or("");
                if !expected.is_empty() && crate::download::sha1_hex(&bytes) != expected.to_ascii_lowercase() {
                    bail!(tr!("El instalador de {name} llegó dañado", "The {name} installer arrived damaged"));
                }
            }
        }
        let tmp = jar.with_extension("part");
        tokio::fs::write(&tmp, &bytes).await?;
        tokio::fs::rename(&tmp, &jar).await?;
    }

    // Perfil (version.json) y lo que el instalador genera (el juego parcheado).
    let (profile_bytes, install) = {
        let jar = jar.clone();
        tokio::task::spawn_blocking(move || -> Result<(Vec<u8>, Value)> {
            let mut zip = zip::ZipArchive::new(std::fs::File::open(&jar)?).context(crate::i18n::t("Instalador dañado", "Damaged installer"))?;
            let install: Value = serde_json::from_slice(&read_entry(&mut zip, "install_profile.json")?)?;
            let json = install["json"].as_str().unwrap_or("/version.json").trim_start_matches('/').to_string();
            let profile = read_entry(&mut zip, &json)
                .map_err(|_| anyhow!(crate::i18n::t("Esta versión de Forge es demasiado antigua para TiquiLauncher (usa Minecraft 1.12.2 o más nuevo)", "This Forge version is too old for TiquiLauncher (use Minecraft 1.12.2 or newer)")))?;
            Ok((profile, install))
        })
        .await??
    };
    let profile: LoaderProfile = serde_json::from_slice(&profile_bytes).with_context(|| tr!("Perfil de {name} inválido", "Invalid {name} profile"))?;
    let libs = root.join("libraries");
    let mut files: Vec<PathBuf> = profile
        .libraries
        .iter()
        .filter(|l| l.downloads.as_ref().and_then(|d| d.artifact.as_ref()).is_some_and(|a| a.url.is_empty()))
        .filter_map(|l| maven_path(&l.name))
        .map(|p| libs.join(p))
        .collect();
    if let Some(p) = data_artifact(&install["data"]["PATCHED"]) {
        files.push(libs.join(p));
    }

    // El instalador pide que exista launcher_profiles.json (como en .minecraft).
    let profiles = root.join("launcher_profiles.json");
    if !profiles.exists() {
        tokio::fs::write(&profiles, br#"{"profiles":{}}"#).await?;
    }

    crate::download::emit_progress(app, instance, &tr!("Instalando {name} (puede tardar un minuto)", "Installing {name} (may take a minute)"), 0, 0);
    let mut cmd = tokio::process::Command::new(java);
    cmd.arg("-jar").arg(&jar).arg("--installClient").arg(root).current_dir(&dir);
    #[cfg(windows)]
    cmd.creation_flags(0x0800_0000); // CREATE_NO_WINDOW
    let out = cmd.output().await.with_context(|| tr!("No se pudo ejecutar el instalador de {name}", "Couldn't run the {name} installer"))?;
    if !out.status.success() {
        let text = String::from_utf8_lossy(&out.stdout);
        let tail: Vec<&str> = text.lines().rev().take(6).collect();
        let tail: Vec<&str> = tail.into_iter().rev().collect();
        bail!(tr!("El instalador de {name} falló:\n{}", "The {name} installer failed:\n{}", tail.join("\n")));
    }
    if let Some(missing) = files.iter().find(|f| !f.exists()) {
        bail!(tr!("El instalador de {name} no generó {}", "The {name} installer didn't produce {}", missing.display()));
    }

    tokio::fs::write(&profile_path, &profile_bytes).await?;
    tokio::fs::write(&marker, serde_json::to_vec(&Installed { files })?).await?;
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn prefijos_neoforge() {
        assert_eq!(neoforge_prefix("1.21.1"), "21.1.");
        assert_eq!(neoforge_prefix("1.21"), "21.0.");
        assert_eq!(neoforge_prefix("1.20.4"), "20.4.");
        assert_eq!(neoforge_prefix("26.3"), "26.3.0.");
        assert_eq!(neoforge_prefix("26.3.1"), "26.3.1.");
    }

    #[test]
    fn legacy_fabric() {
        assert!(is_legacy_fabric("fabric", "1.8.9") && is_legacy_fabric("fabric", "1.13.2"));
        assert!(!is_legacy_fabric("fabric", "1.14") && !is_legacy_fabric("fabric", "1.21.11") && !is_legacy_fabric("fabric", "26.3"));
        assert!(!is_legacy_fabric("quilt", "1.8.9"));
    }

    #[test]
    fn forge_desde_1_12_2() {
        for v in ["1.12.2", "1.13.2", "1.21", "26.4.1"] {
            assert!(forge_installable(v), "{v}");
        }
        for v in ["1.12.1", "1.12", "1.8.9", "1.0", "26.4-snapshot-1", "1.7.10_pre4", ""] {
            assert!(!forge_installable(v), "{v}");
        }
    }

    /// Con internet: cargo test --lib -- --ignored versiones_reales
    #[tokio::test]
    #[ignore]
    async fn versiones_reales() {
        let all: Vec<String> = ["26.4.1", "1.21.1", "1.20.1", "1.14.4", "1.14", "1.13.2", "1.13", "1.12.2", "1.12", "1.8.9", "1.7.10", "1.0", "24w14a"].map(String::from).to_vec();
        for (loader, esperado) in [
            ("vanilla", all.join(" ")),
            ("fabric", "26.4.1 1.21.1 1.20.1 1.14.4 1.14 1.13.2 1.12.2 1.8.9 1.7.10 24w14a".into()),
            ("quilt", "26.4.1 1.21.1 1.20.1 1.14.4 24w14a".into()),
            ("forge", "26.4.1 1.21.1 1.20.1 1.14.4 1.13.2 1.12.2".into()),
            ("neoforge", "26.4.1 1.21.1".into()),
        ] {
            assert_eq!(supported_versions(loader, &all).await.unwrap().join(" "), esperado, "{loader}");
        }
        let e = latest_version("fabric", "1.0").await.unwrap_err().to_string();
        assert!(!e.contains("http"), "{e}");
    }

    #[test]
    fn quilt_mas_nuevo() {
        let l: Vec<Value> = ["0.20.0-beta.9", "0.24.0", "0.9.1", "0.30.2", "0.31.0-beta.9", "0.18.4-pre.2"]
            .iter()
            .map(|v| serde_json::json!({ "loader": { "version": v } }))
            .collect();
        assert_eq!(stable_versions(&l), ["0.30.2", "0.24.0", "0.9.1"]);
        assert!(stable_versions(&[]).is_empty());
    }

    #[test]
    fn orden_numerico() {
        assert!(numeric("26.3.0.119") > numeric("26.3.0.20"));
    }
}
