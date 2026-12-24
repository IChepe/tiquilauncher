//! CurseForge: buscar e instalar mods, resource packs, shaders, data packs y modpacks.
//!
//! La API de CurseForge exige una API key, y CurseForge no permite publicarla.
//! Por eso el launcher NO la lleva: habla con un servidor intermediario en Cloudflare
//! (ver cloudflare/curseforge-proxy) que guarda la key como secreto.
//!
//! Solo para probar en tu PC: si al compilar existe `src-tauri/curseforge.key`
//! (ignorado por git) o la variable TIQUI_CF_API_KEY, se usa la API directa con esa key.
//!
//! Los resultados se devuelven con el mismo formato que Modrinth para que la interfaz
//! los muestre igual. Los ids de CurseForge llevan el prefijo "cf:" (por ejemplo "cf:238222").

use crate::download::{self, DlTask, http};
use crate::instances::{self, Instance};
use crate::loader;
use crate::modrinth::{self, ContentMeta};
use anyhow::{Context, Result, anyhow, bail};
use serde::Serialize;
use serde_json::{Value, json};
use std::collections::{HashMap, HashSet};
use std::io::Read;
use tauri::AppHandle;

const API: &str = "https://api.curseforge.com/v1";
/// Servidor intermediario (Cloudflare Worker). Es público a propósito: no contiene la key.
/// Se puede cambiar al compilar con TIQUI_CF_PROXY.
const DEFAULT_PROXY: &str = "https://tiquilauncher-curseforge.tiquilauncher.workers.dev";
const MINECRAFT: u32 = 432;
pub const PREFIX: &str = "cf:";

#[derive(Debug, Clone, Serialize)]
pub struct ManualFile {
    pub name: String,
    pub url: String,
}

pub fn api_key() -> Option<&'static str> {
    option_env!("TIQUI_CF_API_KEY").filter(|k| !k.trim().is_empty())
}

fn proxy() -> Option<&'static str> {
    option_env!("TIQUI_CF_PROXY")
        .unwrap_or(DEFAULT_PROXY)
        .trim()
        .trim_end_matches('/')
        .split_whitespace()
        .next()
        // https siempre; http solo para probar el servidor en la propia PC.
        .filter(|p| p.starts_with("https://") || p.starts_with("http://127.0.0.1"))
}

pub fn enabled() -> bool {
    api_key().is_some() || proxy().is_some()
}

/// A dónde se envían las consultas: la API directa (solo pruebas locales con key)
/// o el servidor intermediario, que agrega la key por su cuenta.
fn endpoint() -> Result<(String, Option<&'static str>)> {
    if let Some(k) = api_key() {
        return Ok((API.to_string(), Some(k)));
    }
    if let Some(p) = proxy() {
        return Ok((format!("{p}/v1"), None));
    }
    bail!(crate::i18n::t("CurseForge no está configurado en esta versión de TiquiLauncher.", "CurseForge isn't set up in this build of TiquiLauncher."))
}

fn class_id(kind: &str) -> Result<u32> {
    Ok(match kind {
        "mod" => 6,
        "modpack" => 4471,
        "resourcepack" => 12,
        "shader" => 6552,
        "datapack" => 6945,
        _ => bail!(tr!("Tipo de contenido desconocido: {kind}", "Unknown content type: {kind}")),
    })
}

fn kind_of_class(class: u64) -> &'static str {
    match class {
        12 => "resourcepack",
        6552 => "shader",
        6945 => "datapack",
        4471 => "modpack",
        _ => "mod",
    }
}

fn loader_type(loader: &str) -> Option<u32> {
    match loader {
        "forge" => Some(1),
        "fabric" => Some(4),
        "quilt" => Some(5),
        "neoforge" => Some(6),
        _ => None,
    }
}

async fn get(path: &str, query: &[(&str, String)]) -> Result<Value> {
    let (base, key) = endpoint()?;
    let mut req = http().get(format!("{base}{path}"));
    if let Some(k) = key {
        req = req.header("x-api-key", k);
    }
    let res = req
        .header("Accept", "application/json")
        .query(query)
        .send()
        .await
        .context(crate::i18n::t("No se pudo conectar con CurseForge", "Couldn't connect to CurseForge"))?;
    check(res).await
}

async fn post(path: &str, body: Value) -> Result<Value> {
    let (base, key) = endpoint()?;
    let mut req = http().post(format!("{base}{path}"));
    if let Some(k) = key {
        req = req.header("x-api-key", k);
    }
    let res = req
        .header("Accept", "application/json")
        .json(&body)
        .send()
        .await
        .context(crate::i18n::t("No se pudo conectar con CurseForge", "Couldn't connect to CurseForge"))?;
    check(res).await
}

async fn check(res: reqwest::Response) -> Result<Value> {
    match res.status().as_u16() {
        403 => bail!(crate::i18n::t("CurseForge rechazó la consulta (403). Intenta de nuevo más tarde.", "CurseForge rejected the request (403). Try again later.")),
        429 => bail!(crate::i18n::t("Demasiadas búsquedas seguidas en CurseForge. Espera un momento.", "Too many CurseForge searches in a row. Wait a moment.")),
        s if s >= 400 => bail!(tr!("CurseForge respondió con error {s}", "CurseForge answered with error {s}")),
        _ => Ok(res.json().await?),
    }
}

/// Pasa un proyecto de CurseForge al formato de Modrinth que usa la interfaz.
fn to_hit(m: &Value, kind: &str) -> Value {
    json!({
        "project_id": format!("{PREFIX}{}", m["id"]),
        "slug": m["slug"],
        "title": m["name"],
        "description": m["summary"],
        "author": m["authors"][0]["name"].as_str().unwrap_or("CurseForge"),
        "icon_url": m["logo"]["thumbnailUrl"],
        "downloads": m["downloadCount"].as_f64().unwrap_or(0.0) as u64,
        "follows": m["thumbsUpCount"].as_u64().unwrap_or(0),
        "categories": m["categories"].as_array().map(|c| c.iter().filter_map(|x| x["name"].as_str()).take(3).collect::<Vec<_>>()).unwrap_or_default(),
        "project_type": kind,
    })
}

pub async fn search(
    query: &str,
    kind: &str,
    game_version: Option<&str>,
    loader: Option<&str>,
    index: &str,
    offset: u32,
) -> Result<Value> {
    let sort = match index {
        "downloads" => 6,
        "updated" | "newest" => 3,
        _ => 2, // popularidad
    };
    let mut q: Vec<(&str, String)> = vec![
        ("gameId", MINECRAFT.to_string()),
        ("classId", class_id(kind)?.to_string()),
        ("searchFilter", query.to_string()),
        ("sortField", sort.to_string()),
        ("sortOrder", "desc".into()),
        ("pageSize", "20".into()),
        ("index", offset.min(9980).to_string()),
    ];
    if let Some(gv) = game_version.filter(|s| !s.is_empty()) {
        q.push(("gameVersion", gv.to_string()));
    }
    if kind == "modpack" {
        // Solo modpacks que el launcher puede instalar (Forge, Fabric, Quilt y NeoForge).
        q.push(("modLoaderTypes", "[1,4,5,6]".into()));
    } else if kind == "mod" {
        if let Some(t) = loader.and_then(loader_type) {
            q.push(("modLoaderType", t.to_string()));
        }
    }
    let r = get("/mods/search", &q).await?;
    let hits: Vec<Value> = r["data"].as_array().into_iter().flatten().map(|m| to_hit(m, kind)).collect();
    let total = r["pagination"]["totalCount"].as_u64().unwrap_or(hits.len() as u64).min(10000);
    Ok(json!({ "hits": hits, "offset": offset, "limit": 20, "total_hits": total }))
}

fn parse_id(project: &str) -> Result<u64> {
    project
        .strip_prefix(PREFIX)
        .unwrap_or(project)
        .parse()
        .map_err(|_| anyhow!(crate::i18n::t("Id de CurseForge inválido", "Invalid CurseForge id")))
}

fn sha1_of(file: &Value) -> Option<String> {
    file["hashes"]
        .as_array()?
        .iter()
        .find(|h| h["algo"] == 1)
        .and_then(|h| h["value"].as_str())
        .map(String::from)
}

fn website(m: &Value) -> String {
    m["links"]["websiteUrl"].as_str().unwrap_or("https://www.curseforge.com/minecraft").to_string()
}

/// Archivo más reciente compatible con la instancia.
async fn compatible_file(mod_id: u64, kind: &str, inst: &Instance) -> Result<Value> {
    let loaders: Vec<Option<u32>> = match kind {
        "mod" if inst.loader == "quilt" => vec![loader_type("quilt"), loader_type("fabric")],
        "mod" => vec![loader_type(&inst.loader)],
        _ => vec![None],
    };
    for lt in loaders {
        let mut q = vec![("gameVersion", inst.version.clone()), ("pageSize", "50".to_string())];
        if let Some(t) = lt {
            q.push(("modLoaderType", t.to_string()));
        }
        let r = get(&format!("/mods/{mod_id}/files"), &q).await?;
        let mut files: Vec<Value> = r["data"].as_array().cloned().unwrap_or_default();
        files.sort_by(|a, b| b["fileDate"].as_str().cmp(&a["fileDate"].as_str()));
        if let Some(f) = files.into_iter().next() {
            return Ok(f);
        }
    }
    bail!(tr!("No hay un archivo compatible con Minecraft {} ({})", "There's no file compatible with Minecraft {} ({})",
        inst.version,
        loader::display_name(&inst.loader)
    ))
}

/// Instala un proyecto de CurseForge (y sus dependencias obligatorias si es un mod).
pub async fn install(
    app: &AppHandle,
    root: &std::path::Path,
    inst: &Instance,
    project: &str,
    kind: &str,
    world: Option<&str>,
) -> Result<Vec<String>> {
    modrinth::check_kind(kind)?;
    if kind == "mod" && inst.loader == "vanilla" {
        bail!(crate::i18n::t("Esta instancia es Vanilla. Crea una instancia con Fabric, Quilt, NeoForge o Forge para usar mods.", "This is a Vanilla instance. Create an instance with Fabric, Quilt, NeoForge or Forge to use mods."));
    }
    let root_id = parse_id(project)?;
    let inst_dir = instances::instance_dir(root, &inst.id)?;
    let mut idx = modrinth::load_index(&inst_dir);
    let installed: HashSet<String> = idx.values().map(|m| m.project_id.clone()).collect();
    let progress_key = format!("install:{project}");

    let mut queue = vec![root_id];
    let mut seen = HashSet::new();
    let mut done = Vec::new();

    while let Some(id) = queue.pop() {
        if !seen.insert(id) {
            continue;
        }
        let pid = format!("{PREFIX}{id}");
        if id != root_id && installed.contains(&pid) {
            continue;
        }
        let m = get(&format!("/mods/{id}"), &[]).await?["data"].clone();
        let title = m["name"].as_str().unwrap_or("?").to_string();
        let file = compatible_file(id, kind, inst).await.with_context(|| title.clone())?;
        let Some(url) = file["downloadUrl"].as_str() else {
            bail!(tr!("El autor de \"{title}\" no permite descargarlo desde launchers. Descárgalo en {} y ponlo en la carpeta de la instancia.", "The author of \"{title}\" doesn't allow launcher downloads. Download it from {} and put it in the instance folder.",
                website(&m)
            ));
        };
        let filename = modrinth::safe_file_name(file["fileName"].as_str().unwrap_or_default())?;
        let rel = modrinth::folder_for(kind, world)?.join(&filename);
        let rel_key = rel.to_string_lossy().replace('\\', "/");

        download::download_all(
            app,
            &progress_key,
            &format!("Descargando {title}"),
            vec![DlTask {
                url: url.to_string(),
                path: inst_dir.join(&rel),
                sha1: sha1_of(&file),
                size: file["fileLength"].as_u64(),
            }],
        )
        .await?;

        let old: Vec<String> = idx
            .iter()
            .filter(|(k, meta)| meta.project_id == pid && **k != rel_key)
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
                project_id: pid,
                version_id: file["id"].to_string(),
                title: title.clone(),
                icon_url: m["logo"]["thumbnailUrl"].as_str().map(String::from),
            },
        );
        done.push(title);

        if kind == "mod" {
            for dep in file["dependencies"].as_array().into_iter().flatten() {
                if dep["relationType"] == 3 {
                    if let Some(d) = dep["modId"].as_u64() {
                        queue.push(d);
                    }
                }
            }
        }
    }
    modrinth::save_index(&inst_dir, &idx)?;
    Ok(done)
}

/// Todos los archivos de un proyecto para un cargador. CurseForge los entrega de 50 en 50:
/// la primera página dice cuántos hay y las demás se piden a la vez.
async fn loader_files(id: u64, loader_type: &str) -> Result<Vec<Value>> {
    const PAGE: u64 = 50;
    const MAX: u64 = 1000;
    let page = |index: u64| async move {
        get(
            &format!("/mods/{id}/files"),
            &[("pageSize", PAGE.to_string()), ("index", index.to_string()), ("modLoaderType", loader_type.to_string())],
        )
        .await
    };
    let first = page(0).await?;
    let total = first["pagination"]["totalCount"].as_u64().unwrap_or(0).min(MAX);
    let rest = futures::future::try_join_all((1..total.div_ceil(PAGE)).map(|n| page(n * PAGE))).await?;
    Ok(std::iter::once(first)
        .chain(rest)
        .flat_map(|p| p["data"].as_array().cloned().unwrap_or_default())
        .collect())
}

/// Archivos (versiones) de un modpack para Forge, Fabric, Quilt y NeoForge, del más nuevo al más viejo.
/// Junto a cada archivo van sus cargadores: se sacan de la búsqueda por cargador, porque
/// algunos archivos no traen el cargador en sus etiquetas.
async fn pack_files(id: u64) -> Result<Vec<(Value, Vec<&'static str>)>> {
    let mut list: Vec<(Value, Vec<&'static str>)> = Vec::new();
    let mut index: HashMap<u64, usize> = HashMap::new();
    for (lt, name) in [("1", "forge"), ("4", "fabric"), ("5", "quilt"), ("6", "neoforge")] {
        for f in loader_files(id, lt).await? {
            let fid = f["id"].as_u64().unwrap_or(0);
            match index.get(&fid) {
                Some(&i) => list[i].1.push(name),
                None => {
                    index.insert(fid, list.len());
                    list.push((f, vec![name]));
                }
            }
        }
    }
    list.sort_by(|a, b| b.0["fileDate"].as_str().cmp(&a.0["fileDate"].as_str()));
    Ok(list)
}

/// Versiones de un modpack de CurseForge, con el mismo formato que Modrinth.
pub async fn modpack_versions(project: &str) -> Result<Vec<modrinth::PackVersion>> {
    let id = parse_id(project)?;
    Ok(pack_files(id)
        .await?
        .iter()
        .map(|(f, loaders)| {
            let tags: Vec<&str> = f["gameVersions"].as_array().into_iter().flatten().filter_map(|g| g.as_str()).collect();
            let name = f["displayName"].as_str().or(f["fileName"].as_str()).unwrap_or_default().to_string();
            modrinth::PackVersion {
                id: f["id"].as_u64().unwrap_or(0).to_string(),
                number: name.clone(),
                name,
                game_versions: tags
                    .iter()
                    .filter(|g| g.chars().next().is_some_and(|c| c.is_ascii_digit()) && g.contains('.'))
                    .map(|g| g.to_string())
                    .collect(),
                loaders: loaders.iter().map(|l| l.to_string()).collect(),
                date: f["fileDate"].as_str().unwrap_or_default().to_string(),
            }
        })
        .collect())
}

/// Crea una instancia nueva a partir de un modpack de CurseForge.
/// `version`: id del archivo elegido; sin él se usa el más reciente.
/// Devuelve también los archivos que el autor no deja descargar automáticamente.
pub async fn install_modpack(
    app: &AppHandle,
    root: &std::path::Path,
    project: &str,
    version: Option<&str>,
) -> Result<(Instance, Vec<ManualFile>)> {
    let id = parse_id(project)?;
    let key_name = format!("install:{project}");
    download::emit_progress(app, &key_name, crate::i18n::t("Buscando la versión", "Looking for the version"), 0, 0);

    let m = get(&format!("/mods/{id}"), &[]).await?["data"].clone();
    let pack = match version {
        Some(fid) => {
            let fid: u64 = fid.parse().map_err(|_| anyhow!(crate::i18n::t("Id de CurseForge inválido", "Invalid CurseForge id")))?;
            let files = post("/mods/files", json!({ "fileIds": [fid] })).await?;
            let f = files["data"].as_array().and_then(|a| a.first()).cloned();
            match f {
                Some(f) if f["modId"].as_u64() == Some(id) => f,
                _ => bail!(crate::i18n::t("No se encontró esa versión del modpack", "That modpack version wasn't found")),
            }
        }
        // Algunos modpacks tienen versiones para varios cargadores: se toma la más reciente.
        None => pack_files(id)
            .await?
            .into_iter()
            .next()
            .map(|(f, _)| f)
            .ok_or_else(|| anyhow!(crate::i18n::t("El modpack no tiene archivos", "The modpack has no files")))?,
    };
    let url = pack["downloadUrl"].as_str().ok_or_else(|| {
        anyhow!(tr!("El autor de este modpack no permite descargarlo desde launchers. Búscalo en {}", "This modpack's author doesn't allow launcher downloads. Find it at {}", website(&m)))
    })?;

    download::emit_progress(app, &key_name, crate::i18n::t("Descargando modpack", "Downloading modpack"), 0, 0);
    let bytes = http().get(url).send().await?.error_for_status()?.bytes().await?;
    if let Some(expected) = sha1_of(&pack) {
        if download::sha1_hex(&bytes) != expected {
            bail!(crate::i18n::t("El modpack llegó dañado (hash incorrecto)", "The modpack arrived damaged (wrong hash)"));
        }
    }
    install_zip(
        app,
        root,
        &key_name,
        bytes.to_vec(),
        m["name"].as_str().unwrap_or("Modpack"),
        m["logo"]["thumbnailUrl"].as_str().map(String::from),
    )
    .await
}

/// Crea una instancia a partir del .zip de un modpack de CurseForge (descargado o importado del disco).
pub async fn install_zip(
    app: &AppHandle,
    root: &std::path::Path,
    key_name: &str,
    bytes: Vec<u8>,
    fallback_name: &str,
    icon_url: Option<String>,
) -> Result<(Instance, Vec<ManualFile>)> {
    let mut zip = zip::ZipArchive::new(std::io::Cursor::new(bytes)).context(crate::i18n::t("Modpack inválido", "Invalid modpack"))?;
    let manifest: Value = {
        let mut f = zip.by_name("manifest.json").context(crate::i18n::t("El modpack no tiene manifest.json", "The modpack has no manifest.json"))?;
        let mut s = String::new();
        f.read_to_string(&mut s)?;
        serde_json::from_str(&s)?
    };

    let mc = manifest["minecraft"]["version"]
        .as_str()
        .ok_or_else(|| anyhow!(crate::i18n::t("El modpack no indica la versión de Minecraft", "The modpack doesn't say which Minecraft version it uses")))?;
    let loaders = manifest["minecraft"]["modLoaders"].as_array().cloned().unwrap_or_default();
    let primary = loaders
        .iter()
        .find(|l| l["primary"].as_bool() == Some(true))
        .or_else(|| loaders.first())
        .and_then(|l| l["id"].as_str())
        .unwrap_or("");
    let (loader_name, loader_version) = match primary.split_once('-') {
        Some(("fabric", v)) => ("fabric", v.to_string()),
        Some(("quilt", v)) => ("quilt", v.to_string()),
        Some(("forge", v)) => ("forge", v.to_string()),
        // NeoForge para 1.20.1 se publicaba como "neoforge-1.20.1-47.1.x" (era Forge); no se soporta.
        Some(("neoforge", v)) if !v.contains('-') => ("neoforge", v.to_string()),
        Some(("neoforge", _)) => bail!(crate::i18n::t("Este modpack usa NeoForge para 1.20.1, que TiquiLauncher no soporta.", "This modpack uses NeoForge for 1.20.1, which TiquiLauncher doesn't support.")),
        _ => ("vanilla", String::new()),
    };

    let name: String = manifest["name"].as_str().unwrap_or(fallback_name).chars().take(40).collect();
    let name = if name.trim().is_empty() { "Modpack".to_string() } else { name };
    let inst = instances::create(
        root,
        &name,
        mc,
        loader_name,
        (loader_name != "vanilla").then_some(loader_version),
        icon_url,
    )?;
    let inst_dir = instances::instance_dir(root, &inst.id)?;

    let result: Result<Vec<ManualFile>> = async {
        let entries: Vec<(u64, u64)> = manifest["files"]
            .as_array()
            .into_iter()
            .flatten()
            .filter_map(|f| Some((f["projectID"].as_u64()?, f["fileID"].as_u64()?)))
            .collect();
        let mut manual = Vec::new();
        let mut tasks = Vec::new();

        if !entries.is_empty() {
            download::emit_progress(app, &key_name, crate::i18n::t("Leyendo la lista de mods", "Reading the mod list"), 0, 0);
            let file_ids: Vec<u64> = entries.iter().map(|e| e.1).collect();
            let mod_ids: Vec<u64> = entries.iter().map(|e| e.0).collect();
            let files = post("/mods/files", json!({ "fileIds": file_ids })).await?;
            let mods = post("/mods", json!({ "modIds": mod_ids })).await?;
            let mods: HashMap<u64, Value> = mods["data"]
                .as_array()
                .into_iter()
                .flatten()
                .filter_map(|m| Some((m["id"].as_u64()?, m.clone())))
                .collect();

            for f in files["data"].as_array().into_iter().flatten() {
                let mod_id = f["modId"].as_u64().unwrap_or(0);
                let project = mods.get(&mod_id);
                let folder = match kind_of_class(project.and_then(|p| p["classId"].as_u64()).unwrap_or(6)) {
                    "resourcepack" => "resourcepacks",
                    "shader" => "shaderpacks",
                    _ => "mods",
                };
                let filename = modrinth::safe_file_name(f["fileName"].as_str().unwrap_or_default())?;
                match f["downloadUrl"].as_str() {
                    Some(url) => tasks.push(DlTask {
                        url: url.to_string(),
                        path: inst_dir.join(folder).join(&filename),
                        sha1: sha1_of(f),
                        size: f["fileLength"].as_u64(),
                    }),
                    None => manual.push(ManualFile {
                        name: project.and_then(|p| p["name"].as_str()).unwrap_or(&filename).to_string(),
                        url: project.map(website).unwrap_or_default(),
                    }),
                }
            }
        }
        download::download_all(app, &key_name, crate::i18n::t("Descargando mods del modpack", "Downloading the modpack's mods"), tasks).await?;

        download::emit_progress(app, &key_name, crate::i18n::t("Copiando configuración", "Copying configuration"), 0, 0);
        let overrides = format!("{}/", manifest["overrides"].as_str().unwrap_or("overrides"));
        for i in 0..zip.len() {
            let mut entry = zip.by_index(i)?;
            if entry.is_dir() {
                continue;
            }
            let name = entry.name().to_string();
            let Some(rest) = name.strip_prefix(&overrides) else { continue };
            let out = inst_dir.join(modrinth::safe_rel(rest)?);
            if let Some(parent) = out.parent() {
                std::fs::create_dir_all(parent)?;
            }
            let mut file = std::fs::File::create(&out)?;
            std::io::copy(&mut entry, &mut file)?;
        }
        Ok(manual)
    }
    .await;

    match result {
        Ok(manual) => Ok((inst, manual)),
        Err(e) => {
            let _ = instances::delete(root, &inst.id);
            Err(e)
        }
    }
}
