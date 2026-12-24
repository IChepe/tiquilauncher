//! Modrinth: buscar e instalar mods, resource packs, shaders, data packs y modpacks (.mrpack).

use crate::download::{self, DlTask, fetch_json, http};
use crate::instances::{self, Instance};
use crate::loader;
use anyhow::{Context, Result, anyhow, bail};
use serde::{Deserialize, Serialize};
use serde_json::{Value, json};
use std::collections::{BTreeMap, HashSet};
use std::io::Read;
use std::path::{Component, Path, PathBuf};
use tauri::AppHandle;

const API: &str = "https://api.modrinth.com/v2";
pub const KINDS: [&str; 5] = ["mod", "modpack", "resourcepack", "shader", "datapack"];

#[derive(Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct ContentMeta {
    pub project_id: String,
    pub version_id: String,
    pub title: String,
    #[serde(default)]
    pub icon_url: Option<String>,
}

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
pub struct ContentItem {
    pub file: String,
    pub enabled: bool,
    pub title: String,
    pub icon_url: Option<String>,
    pub project_id: Option<String>,
}

pub(crate) fn check_kind(kind: &str) -> Result<()> {
    if !KINDS.contains(&kind) {
        bail!(tr!("Tipo de contenido desconocido: {kind}", "Unknown content type: {kind}"));
    }
    Ok(())
}

// ---------- Búsqueda ----------

pub async fn search(
    query: &str,
    kind: &str,
    game_version: Option<&str>,
    loader: Option<&str>,
    index: &str,
    offset: u32,
) -> Result<Value> {
    check_kind(kind)?;
    let mut facets: Vec<Vec<String>> = vec![if kind == "datapack" {
        vec!["categories:datapack".into()]
    } else {
        vec![format!("project_type:{kind}")]
    }];
    if let Some(gv) = game_version.filter(|s| !s.is_empty()) {
        facets.push(vec![format!("versions:{gv}")]);
    }
    if kind == "modpack" {
        // Solo modpacks que el launcher puede instalar.
        facets.push(["fabric", "quilt", "forge", "neoforge"].iter().map(|l| format!("categories:{l}")).collect());
    } else if let Some(l) = loader.filter(|l| !l.is_empty() && *l != "vanilla") {
        if kind == "mod" {
            // Los mods de Fabric también funcionan en Quilt.
            let mut any = vec![format!("categories:{l}")];
            if l == "quilt" {
                any.push("categories:fabric".into());
            }
            facets.push(any);
        }
    }
    let index = if ["relevance", "downloads", "follows", "newest", "updated"].contains(&index) {
        index
    } else {
        "relevance"
    };
    let res = http()
        .get(format!("{API}/search"))
        .query(&[
            ("query", query.to_string()),
            ("facets", serde_json::to_string(&facets)?),
            ("index", index.to_string()),
            ("limit", "20".to_string()),
            ("offset", offset.to_string()),
        ])
        .send()
        .await
        .context(crate::i18n::t("No se pudo conectar con Modrinth", "Couldn't connect to Modrinth"))?
        .error_for_status()?;
    Ok(res.json().await?)
}

// ---------- Utilidades de instalación ----------

fn index_path(inst_dir: &Path) -> PathBuf {
    inst_dir.join("tiqui-content.json")
}

pub(crate) fn load_index(inst_dir: &Path) -> BTreeMap<String, ContentMeta> {
    std::fs::read(index_path(inst_dir))
        .ok()
        .and_then(|b| serde_json::from_slice(&b).ok())
        .unwrap_or_default()
}

pub(crate) fn save_index(inst_dir: &Path, idx: &BTreeMap<String, ContentMeta>) -> Result<()> {
    std::fs::write(index_path(inst_dir), serde_json::to_vec_pretty(idx)?)?;
    Ok(())
}

/// Ruta relativa segura: sin `..`, sin rutas absolutas.
pub(crate) fn safe_rel(p: &str) -> Result<PathBuf> {
    let path = Path::new(p);
    if p.is_empty() || !path.components().all(|c| matches!(c, Component::Normal(_))) {
        bail!(tr!("Ruta de archivo no permitida: {p}", "File path not allowed: {p}"));
    }
    Ok(path.to_path_buf())
}

pub(crate) fn safe_file_name(name: &str) -> Result<String> {
    let rel = safe_rel(name)?;
    if rel.components().count() != 1 {
        bail!(tr!("Nombre de archivo no permitido: {name}", "File name not allowed: {name}"));
    }
    Ok(name.to_string())
}

pub(crate) fn folder_for(kind: &str, world: Option<&str>) -> Result<PathBuf> {
    Ok(match kind {
        "mod" => PathBuf::from("mods"),
        "resourcepack" => PathBuf::from("resourcepacks"),
        "shader" => PathBuf::from("shaderpacks"),
        "datapack" => {
            let w = world.ok_or_else(|| anyhow!(crate::i18n::t("Elige un mundo para instalar el data pack", "Pick a world to install the data pack in")))?;
            PathBuf::from("saves").join(safe_file_name(w)?).join("datapacks")
        }
        _ => bail!(crate::i18n::t("No se puede instalar este tipo aquí", "This type can't be installed here")),
    })
}

fn primary_file(version: &Value) -> Result<&Value> {
    let files = version["files"].as_array().ok_or_else(|| anyhow!(crate::i18n::t("La versión no tiene archivos", "The version has no files")))?;
    files
        .iter()
        .find(|f| f["primary"].as_bool() == Some(true))
        .or_else(|| files.first())
        .ok_or_else(|| anyhow!(crate::i18n::t("La versión no tiene archivos", "The version has no files")))
}

async fn compatible_version(project: &str, kind: &str, inst: &Instance) -> Result<Value> {
    let mut q: Vec<(&str, String)> = vec![("game_versions", json!([inst.version]).to_string())];
    match kind {
        "mod" => {
            let loaders = if inst.loader == "quilt" { json!(["quilt", "fabric"]) } else { json!([inst.loader]) };
            q.push(("loaders", loaders.to_string()));
        }
        "datapack" => q.push(("loaders", json!(["datapack"]).to_string())),
        _ => {}
    }
    let versions: Vec<Value> = http()
        .get(format!("{API}/project/{project}/version"))
        .query(&q)
        .send()
        .await?
        .error_for_status()?
        .json()
        .await?;
    versions.into_iter().next().ok_or_else(|| {
        anyhow!(tr!("No hay una versión compatible con Minecraft {} ({})", "There's no version compatible with Minecraft {} ({})",
            inst.version,
            loader::display_name(&inst.loader)
        ))
    })
}

/// Instala un proyecto (y sus dependencias obligatorias, si es un mod) en una instancia.
/// Devuelve los nombres de lo que se instaló.
pub async fn install(
    app: &AppHandle,
    root: &Path,
    inst: &Instance,
    project: &str,
    kind: &str,
    world: Option<&str>,
) -> Result<Vec<String>> {
    check_kind(kind)?;
    if kind == "mod" && inst.loader == "vanilla" {
        bail!(crate::i18n::t("Esta instancia es Vanilla. Crea una instancia con Fabric, Quilt, NeoForge o Forge para usar mods.", "This is a Vanilla instance. Create an instance with Fabric, Quilt, NeoForge or Forge to use mods."));
    }
    let inst_dir = instances::instance_dir(root, &inst.id)?;
    let mut idx = load_index(&inst_dir);
    let installed: HashSet<String> = idx.values().map(|m| m.project_id.clone()).collect();
    let progress_key = format!("install:{project}");

    let mut queue: Vec<(String, Option<String>)> = vec![(project.to_string(), None)];
    let mut seen = HashSet::new();
    let mut done = Vec::new();

    while let Some((pid, vid)) = queue.pop() {
        if !seen.insert(pid.clone()) {
            continue;
        }
        let is_root = pid == project;
        if !is_root && installed.contains(&pid) {
            continue; // la dependencia ya está instalada
        }
        let proj: Value = fetch_json(&format!("{API}/project/{pid}")).await?;
        let title = proj["title"].as_str().unwrap_or(&pid).to_string();
        let version = match vid {
            Some(v) => fetch_json::<Value>(&format!("{API}/version/{v}")).await?,
            None => compatible_version(&pid, kind, inst).await.with_context(|| title.clone())?,
        };
        let file = primary_file(&version)?;
        let filename = safe_file_name(file["filename"].as_str().unwrap_or_default())?;
        let rel = folder_for(kind, world)?.join(&filename);
        let rel_key = rel.to_string_lossy().replace('\\', "/");

        download::download_all(
            app,
            &progress_key,
            &format!("Descargando {title}"),
            vec![DlTask {
                url: file["url"].as_str().unwrap_or_default().to_string(),
                path: inst_dir.join(&rel),
                sha1: file["hashes"]["sha1"].as_str().map(String::from),
                size: file["size"].as_u64(),
            }],
        )
        .await?;

        // Si había otra versión del mismo proyecto, se borra (actualización).
        let old: Vec<String> = idx
            .iter()
            .filter(|(k, m)| m.project_id == pid && **k != rel_key)
            .map(|(k, _)| k.clone())
            .collect();
        for k in old {
            let _ = std::fs::remove_file(inst_dir.join(&k));
            let _ = std::fs::remove_file(inst_dir.join(format!("{k}.disabled")));
            idx.remove(&k);
        }
        idx.insert(
            rel_key,
            ContentMeta {
                project_id: pid.clone(),
                version_id: version["id"].as_str().unwrap_or_default().to_string(),
                title: title.clone(),
                icon_url: proj["icon_url"].as_str().map(String::from),
            },
        );
        done.push(title);

        if kind == "mod" {
            for dep in version["dependencies"].as_array().into_iter().flatten() {
                if dep["dependency_type"] == "required" {
                    if let Some(dp) = dep["project_id"].as_str() {
                        queue.push((dp.to_string(), dep["version_id"].as_str().map(String::from)));
                    }
                }
            }
        }
    }
    save_index(&inst_dir, &idx)?;
    Ok(done)
}

// ---------- Contenido instalado ----------

fn content_folder(kind: &str) -> Result<&'static str> {
    Ok(match kind {
        "mod" => "mods",
        "resourcepack" => "resourcepacks",
        "shader" => "shaderpacks",
        _ => bail!(crate::i18n::t("Tipo no listable", "This type can't be listed")),
    })
}

pub fn list_content(root: &Path, inst_id: &str, kind: &str) -> Result<Vec<ContentItem>> {
    let inst_dir = instances::instance_dir(root, inst_id)?;
    let folder = content_folder(kind)?;
    let idx = load_index(&inst_dir);
    let mut out = Vec::new();
    let Ok(entries) = std::fs::read_dir(inst_dir.join(folder)) else {
        return Ok(out);
    };
    for e in entries.flatten() {
        let file = e.file_name().to_string_lossy().into_owned();
        // El mod de capas lo maneja el launcher: no se muestra en la lista.
        if folder == "mods" && (crate::capes::is_mod_file(&file) || crate::tiquiclient::is_mod_file(&file)) {
            continue;
        }
        let enabled = !file.ends_with(".disabled");
        let base = file.trim_end_matches(".disabled").to_string();
        let meta = idx.get(&format!("{folder}/{base}"));
        out.push(ContentItem {
            title: meta.map(|m| m.title.clone()).unwrap_or_else(|| base.clone()),
            icon_url: meta.and_then(|m| m.icon_url.clone()),
            project_id: meta.map(|m| m.project_id.clone()),
            file: base,
            enabled,
        });
    }
    out.sort_by(|a, b| a.title.to_lowercase().cmp(&b.title.to_lowercase()));
    Ok(out)
}

pub fn toggle_content(root: &Path, inst_id: &str, kind: &str, file: &str, enabled: bool) -> Result<()> {
    let dir = instances::instance_dir(root, inst_id)?.join(content_folder(kind)?);
    let file = safe_file_name(file)?;
    let on = dir.join(&file);
    let off = dir.join(format!("{file}.disabled"));
    if enabled && off.exists() {
        std::fs::rename(off, on)?;
    } else if !enabled && on.exists() {
        std::fs::rename(on, off)?;
    }
    Ok(())
}

pub fn delete_content(root: &Path, inst_id: &str, kind: &str, file: &str) -> Result<()> {
    let inst_dir = instances::instance_dir(root, inst_id)?;
    let folder = content_folder(kind)?;
    let file = safe_file_name(file)?;
    let base = inst_dir.join(folder);
    for p in [base.join(&file), base.join(format!("{file}.disabled"))] {
        if p.is_dir() {
            std::fs::remove_dir_all(&p)?;
        } else if p.exists() {
            std::fs::remove_file(&p)?;
        }
    }
    let mut idx = load_index(&inst_dir);
    if idx.remove(&format!("{folder}/{file}")).is_some() {
        save_index(&inst_dir, &idx)?;
    }
    Ok(())
}

pub fn list_worlds(root: &Path, inst_id: &str) -> Result<Vec<String>> {
    let saves = instances::instance_dir(root, inst_id)?.join("saves");
    let mut out: Vec<String> = std::fs::read_dir(saves)
        .map(|r| {
            r.flatten()
                .filter(|e| e.path().join("level.dat").exists())
                .map(|e| e.file_name().to_string_lossy().into_owned())
                .collect()
        })
        .unwrap_or_default();
    out.sort();
    Ok(out)
}

// ---------- Modpacks (.mrpack) ----------

/// Cargadores de modpacks que el launcher sabe instalar.
pub const PACK_LOADERS: [&str; 4] = ["fabric", "quilt", "forge", "neoforge"];

/// Una versión de un modpack, para que el usuario elija cuál instalar.
#[derive(Debug, Clone, Serialize)]
#[serde(rename_all = "camelCase")]
pub struct PackVersion {
    pub id: String,
    pub name: String,
    pub number: String,
    pub game_versions: Vec<String>,
    pub loaders: Vec<String>,
    pub date: String,
}

fn supported_pack(v: &Value) -> bool {
    v["loaders"]
        .as_array()
        .is_some_and(|l| l.iter().any(|x| x.as_str().is_some_and(|x| PACK_LOADERS.contains(&x))))
}

/// Versiones de un modpack de Modrinth que el launcher puede instalar, de la más nueva a la más vieja.
pub async fn modpack_versions(project: &str) -> Result<Vec<PackVersion>> {
    let versions: Vec<Value> = fetch_json(&format!("{API}/project/{project}/version")).await?;
    Ok(versions
        .iter()
        .filter(|v| supported_pack(v))
        .map(|v| PackVersion {
            id: v["id"].as_str().unwrap_or_default().to_string(),
            name: v["name"].as_str().unwrap_or_default().to_string(),
            number: v["version_number"].as_str().unwrap_or_default().to_string(),
            game_versions: v["game_versions"]
                .as_array()
                .into_iter()
                .flatten()
                .filter_map(|g| g.as_str().map(String::from))
                .collect(),
            loaders: v["loaders"]
                .as_array()
                .into_iter()
                .flatten()
                .filter_map(|l| l.as_str())
                .filter(|l| PACK_LOADERS.contains(l))
                .map(String::from)
                .collect(),
            date: v["date_published"].as_str().unwrap_or_default().to_string(),
        })
        .collect())
}

/// Crea una instancia nueva a partir de un modpack de Modrinth.
/// `version`: id de la versión elegida; sin ella se usa la más reciente.
pub async fn install_modpack(app: &AppHandle, root: &Path, project: &str, version: Option<&str>) -> Result<Instance> {
    let key = format!("install:{project}");
    download::emit_progress(app, &key, crate::i18n::t("Buscando la versión", "Looking for the version"), 0, 0);
    let proj: Value = fetch_json(&format!("{API}/project/{project}")).await?;
    let versions: Vec<Value> = fetch_json(&format!("{API}/project/{project}/version")).await?;
    let version = match version {
        Some(id) => versions
            .iter()
            .find(|v| v["id"].as_str() == Some(id))
            .ok_or_else(|| anyhow!(crate::i18n::t("No se encontró esa versión del modpack", "That modpack version wasn't found")))?,
        None => versions.iter().find(|v| supported_pack(v)).ok_or_else(|| {
            anyhow!(crate::i18n::t("Este modpack usa un cargador que TiquiLauncher todavía no soporta.", "This modpack uses a mod loader TiquiLauncher doesn't support yet."))
        })?,
    };
    if !supported_pack(version) {
        bail!(crate::i18n::t("Este modpack usa un cargador que TiquiLauncher todavía no soporta.", "This modpack uses a mod loader TiquiLauncher doesn't support yet."));
    }
    let file = primary_file(version)?;
    let url = file["url"].as_str().unwrap_or_default();

    download::emit_progress(app, &key, crate::i18n::t("Descargando modpack", "Downloading modpack"), 0, 0);
    let bytes = http().get(url).send().await?.error_for_status()?.bytes().await?;
    if let Some(expected) = file["hashes"]["sha1"].as_str() {
        if download::sha1_hex(&bytes) != expected {
            bail!(crate::i18n::t("El modpack llegó dañado (hash incorrecto)", "The modpack arrived damaged (wrong hash)"));
        }
    }
    install_mrpack(
        app,
        root,
        &key,
        bytes.to_vec(),
        proj["title"].as_str().unwrap_or("Modpack"),
        proj["icon_url"].as_str().map(String::from),
    )
    .await
}

/// Crea una instancia a partir del contenido de un archivo .mrpack (descargado o importado del disco).
pub async fn install_mrpack(
    app: &AppHandle,
    root: &Path,
    key: &str,
    bytes: Vec<u8>,
    fallback_name: &str,
    icon_url: Option<String>,
) -> Result<Instance> {
    let mut zip = zip::ZipArchive::new(std::io::Cursor::new(bytes)).context(crate::i18n::t("Archivo .mrpack inválido", "Invalid .mrpack file"))?;
    let index: Value = {
        let mut f = zip.by_name("modrinth.index.json").context(crate::i18n::t("El modpack no tiene índice", "The modpack has no index"))?;
        let mut s = String::new();
        f.read_to_string(&mut s)?;
        serde_json::from_str(&s)?
    };
    let deps = &index["dependencies"];
    let mc = deps["minecraft"].as_str().ok_or_else(|| anyhow!(crate::i18n::t("El modpack no indica la versión de Minecraft", "The modpack doesn't say which Minecraft version it uses")))?;
    let known = ["minecraft", "fabric-loader", "quilt-loader", "neoforge", "forge"];
    if deps.as_object().is_some_and(|d| d.keys().any(|k| !known.contains(&k.as_str()))) {
        bail!(crate::i18n::t("Este modpack usa un cargador que TiquiLauncher todavía no soporta.", "This modpack uses a mod loader TiquiLauncher doesn't support yet."));
    }
    let (loader_name, loader_version) = if let Some(v) = deps["fabric-loader"].as_str() {
        ("fabric", Some(v))
    } else if let Some(v) = deps["quilt-loader"].as_str() {
        ("quilt", Some(v))
    } else if let Some(v) = deps["neoforge"].as_str() {
        ("neoforge", Some(v))
    } else if let Some(v) = deps["forge"].as_str() {
        ("forge", Some(v))
    } else {
        ("vanilla", None)
    };

    let name: String = index["name"].as_str().unwrap_or(fallback_name).chars().take(40).collect();
    let name = if name.trim().is_empty() { "Modpack".to_string() } else { name };
    let inst = instances::create(root, &name, mc, loader_name, loader_version.map(String::from), icon_url)?;
    let inst_dir = instances::instance_dir(root, &inst.id)?;

    let result: Result<()> = async {
        let mut tasks = Vec::new();
        for f in index["files"].as_array().into_iter().flatten() {
            if f["env"]["client"] == "unsupported" {
                continue;
            }
            let rel = safe_rel(f["path"].as_str().unwrap_or_default())?;
            let url = f["downloads"][0].as_str().ok_or_else(|| anyhow!(crate::i18n::t("Archivo sin descarga", "File without a download")))?;
            tasks.push(DlTask {
                url: url.to_string(),
                path: inst_dir.join(rel),
                sha1: f["hashes"]["sha1"].as_str().map(String::from),
                size: f["fileSize"].as_u64(),
            });
        }
        download::download_all(app, &key, crate::i18n::t("Descargando mods del modpack", "Downloading the modpack's mods"), tasks).await?;

        download::emit_progress(app, &key, crate::i18n::t("Copiando configuración", "Copying configuration"), 0, 0);
        for i in 0..zip.len() {
            let mut entry = zip.by_index(i)?;
            if entry.is_dir() {
                continue;
            }
            let name = entry.name().to_string();
            let Some(rest) = name
                .strip_prefix("overrides/")
                .or_else(|| name.strip_prefix("client-overrides/"))
            else {
                continue;
            };
            let out = inst_dir.join(safe_rel(rest)?);
            if let Some(parent) = out.parent() {
                std::fs::create_dir_all(parent)?;
            }
            let mut f = std::fs::File::create(&out)?;
            std::io::copy(&mut entry, &mut f)?;
        }
        Ok(())
    }
    .await;

    if let Err(e) = result {
        let _ = instances::delete(root, &inst.id);
        return Err(e);
    }
    Ok(inst)
}
