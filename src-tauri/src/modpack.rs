//! Importar y exportar modpacks como archivos: .mrpack (Modrinth) y .zip (CurseForge).
//!
//! - Importar: se detecta el formato por su índice (`modrinth.index.json` o `manifest.json`)
//!   y se reutiliza la misma instalación que al bajar un modpack desde Explorar.
//! - Exportar .mrpack: los mods, resource packs y shaders que existen en Modrinth se guardan
//!   como enlaces de descarga (el archivo queda liviano); el resto va dentro de `overrides/`.
//! - Exportar CurseForge: `manifest.json` + todo dentro de `overrides/`, que CurseForge
//!   (y casi todos los launchers) copian tal cual al importar.

use crate::curseforge::{self, ManualFile};
use crate::download::{self, http};
use crate::instances::{self, Instance};
use crate::modrinth;
use anyhow::{Context, Result, anyhow, bail};
use serde_json::{Value, json};
use std::collections::HashMap;
use std::io::Write;
use std::path::{Path, PathBuf};
use tauri::AppHandle;
use zip::write::SimpleFileOptions;

/// Lo que se incluye al exportar (carpetas y archivos de la instancia).
/// Mundos, capturas, registros y la sesión no se incluyen.
const INCLUDE: [&str; 9] = [
    "mods",
    "config",
    "defaultconfigs",
    "kubejs",
    "scripts",
    "resourcepacks",
    "shaderpacks",
    "options.txt",
    "servers.dat",
];
/// Carpetas donde se busca cada archivo en Modrinth.
const LOOKUP: [&str; 3] = ["mods", "resourcepacks", "shaderpacks"];
const MAX_IMPORT: u64 = 1024 * 1024 * 1024;

pub async fn import(app: &AppHandle, root: &Path, path: &Path) -> Result<(Instance, Vec<ManualFile>)> {
    let size = std::fs::metadata(path).context(crate::i18n::t("No se pudo abrir el archivo", "Couldn't open the file"))?.len();
    if size > MAX_IMPORT {
        bail!(crate::i18n::t("El archivo es demasiado grande", "The file is too big"));
    }
    let bytes = std::fs::read(path)?;
    let (has_mr, has_cf) = {
        let zip = zip::ZipArchive::new(std::io::Cursor::new(&bytes))
            .map_err(|_| anyhow!(crate::i18n::t("Ese archivo no es un modpack válido", "That file isn't a valid modpack")))?;
        let names: Vec<&str> = zip.file_names().collect();
        (names.contains(&"modrinth.index.json"), names.contains(&"manifest.json"))
    };
    let fallback = path.file_stem().and_then(|s| s.to_str()).unwrap_or("Modpack").to_string();
    let key = "import:modpack";
    if has_mr {
        modrinth::install_mrpack(app, root, key, bytes, &fallback, None).await.map(|i| (i, vec![]))
    } else if has_cf {
        curseforge::install_zip(app, root, key, bytes, &fallback, None).await
    } else {
        bail!(crate::i18n::t(
            "Ese archivo no es un modpack de Modrinth (.mrpack) ni de CurseForge (.zip)",
            "That file isn't a Modrinth (.mrpack) or CurseForge (.zip) modpack"
        ))
    }
}

/// Archivos a exportar: (ruta relativa con "/", ruta en disco).
fn collect(inst_dir: &Path) -> Result<Vec<(String, PathBuf)>> {
    let mut out = Vec::new();
    for top in INCLUDE {
        let p = inst_dir.join(top);
        if p.is_file() {
            out.push((top.to_string(), p));
        } else if p.is_dir() {
            walk(&p, top, &mut out)?;
        }
    }
    // Sin los mods propios del launcher ni los desactivados.
    out.retain(|(rel, _)| {
        let file = rel.rsplit('/').next().unwrap_or(rel);
        let in_mods = rel.starts_with("mods/") && !rel["mods/".len()..].contains('/');
        !file.ends_with(".disabled")
            && !(in_mods && (crate::capes::is_mod_file(file) || crate::tiquiclient::is_mod_file(file)))
    });
    Ok(out)
}

fn walk(dir: &Path, rel: &str, out: &mut Vec<(String, PathBuf)>) -> Result<()> {
    for e in std::fs::read_dir(dir)?.flatten() {
        let name = e.file_name().to_string_lossy().into_owned();
        let path = e.path();
        let r = format!("{rel}/{name}");
        let ft = e.file_type()?;
        if ft.is_dir() {
            walk(&path, &r, out)?;
        } else if ft.is_file() {
            out.push((r, path));
        }
    }
    Ok(())
}

fn loader_id(inst: &Instance) -> Result<Option<(&'static str, String)>> {
    if inst.loader == "vanilla" {
        return Ok(None);
    }
    let v = inst
        .loader_version
        .clone()
        .ok_or_else(|| anyhow!(crate::i18n::t("La instancia no tiene versión del cargador", "The instance has no loader version")))?;
    let key = match inst.loader.as_str() {
        "fabric" => "fabric-loader",
        "quilt" => "quilt-loader",
        "forge" => "forge",
        "neoforge" => "neoforge",
        other => bail!(tr!("No se puede exportar el cargador {other}", "Can't export the {other} loader")),
    };
    Ok(Some((key, v)))
}

/// Busca en Modrinth los archivos por su SHA-1. Devuelve sha1 → (url, sha512, tamaño).
async fn modrinth_lookup(hashes: &[String]) -> HashMap<String, (String, String, u64)> {
    let mut out = HashMap::new();
    if hashes.is_empty() {
        return out;
    }
    let res = http()
        .post("https://api.modrinth.com/v2/version_files")
        .json(&json!({ "hashes": hashes, "algorithm": "sha1" }))
        .send()
        .await;
    let Ok(res) = res else { return out };
    let Ok(body) = res.json::<HashMap<String, Value>>().await else { return out };
    for (sha1, version) in body {
        let file = version["files"]
            .as_array()
            .into_iter()
            .flatten()
            .find(|f| f["hashes"]["sha1"].as_str() == Some(sha1.as_str()));
        let Some(f) = file else { continue };
        let (Some(url), Some(sha512)) = (f["url"].as_str(), f["hashes"]["sha512"].as_str()) else { continue };
        // Solo descargas desde el CDN de Modrinth (lo exige el formato .mrpack).
        if !url.starts_with("https://cdn.modrinth.com/") {
            continue;
        }
        out.insert(sha1, (url.to_string(), sha512.to_string(), f["size"].as_u64().unwrap_or(0)));
    }
    out
}

pub async fn export(app: &AppHandle, root: &Path, id: &str, format: &str, dest: &Path) -> Result<()> {
    let inst = instances::get(root, id)?;
    let inst_dir = instances::instance_dir(root, id)?;
    let key = format!("export:{id}");
    download::emit_progress(app, &key, crate::i18n::t("Preparando archivos", "Preparing files"), 0, 0);
    let files = collect(&inst_dir)?;
    let loader = loader_id(&inst)?;

    // Primero a un archivo temporal, para no dejar uno a medias si algo falla.
    let tmp = dest.with_extension("tiqui-tmp");
    let result: Result<()> = async {
        let out = std::fs::File::create(&tmp).context(crate::i18n::t("No se pudo crear el archivo", "Couldn't create the file"))?;
        let mut zip = zip::ZipWriter::new(out);
        let opts = SimpleFileOptions::default().compression_method(zip::CompressionMethod::Deflated);

        let mut linked: HashMap<String, (String, String, u64)> = HashMap::new();
        let mut hash_of: HashMap<String, String> = HashMap::new();
        if format == "modrinth" {
            download::emit_progress(app, &key, crate::i18n::t("Buscando mods en Modrinth", "Looking up mods on Modrinth"), 0, 0);
            for (rel, path) in &files {
                let top = rel.split('/').next().unwrap_or_default();
                if LOOKUP.contains(&top) && rel.matches('/').count() == 1 {
                    hash_of.insert(rel.clone(), download::sha1_hex(&std::fs::read(path)?));
                }
            }
            let hashes: Vec<String> = hash_of.values().cloned().collect();
            linked = modrinth_lookup(&hashes).await;
        }

        let total = files.len() as u64;
        let mut index_files = Vec::new();
        for (i, (rel, path)) in files.iter().enumerate() {
            download::emit_progress(app, &key, crate::i18n::t("Empaquetando", "Packing"), i as u64, total);
            if let Some(sha1) = hash_of.get(rel) {
                if let Some((url, sha512, size)) = linked.get(sha1) {
                    index_files.push(json!({
                        "path": rel,
                        "hashes": { "sha1": sha1, "sha512": sha512 },
                        "env": { "client": "required", "server": "required" },
                        "downloads": [url],
                        "fileSize": size,
                    }));
                    continue;
                }
            }
            zip.start_file(format!("overrides/{rel}"), opts)?;
            let mut f = std::fs::File::open(path)?;
            std::io::copy(&mut f, &mut zip)?;
        }

        let name = inst.name.clone();
        if format == "modrinth" {
            let mut deps = serde_json::Map::new();
            deps.insert("minecraft".into(), json!(inst.version));
            if let Some((k, v)) = &loader {
                deps.insert((*k).into(), json!(v));
            }
            let index = json!({
                "formatVersion": 1,
                "game": "minecraft",
                "versionId": "1.0.0",
                "name": name,
                "summary": "Exportado con TiquiLauncher",
                "files": index_files,
                "dependencies": deps,
            });
            zip.start_file("modrinth.index.json", opts)?;
            zip.write_all(serde_json::to_string_pretty(&index)?.as_bytes())?;
        } else {
            let mod_loaders: Vec<Value> = match &loader {
                Some((k, v)) => {
                    let short = k.trim_end_matches("-loader");
                    vec![json!({ "id": format!("{short}-{v}"), "primary": true })]
                }
                None => vec![],
            };
            let manifest = json!({
                "minecraft": { "version": inst.version, "modLoaders": mod_loaders },
                "manifestType": "minecraftModpack",
                "manifestVersion": 1,
                "name": name,
                "version": "1.0.0",
                "author": "",
                "files": [],
                "overrides": "overrides",
            });
            zip.start_file("manifest.json", opts)?;
            zip.write_all(serde_json::to_string_pretty(&manifest)?.as_bytes())?;
        }
        zip.finish()?;
        Ok(())
    }
    .await;

    match result {
        Ok(()) => {
            if dest.exists() {
                std::fs::remove_file(dest)?;
            }
            std::fs::rename(&tmp, dest)?;
            Ok(())
        }
        Err(e) => {
            let _ = std::fs::remove_file(&tmp);
            Err(e)
        }
    }
}
