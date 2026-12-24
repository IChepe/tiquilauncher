//! El corazón del launcher: prepara todos los archivos de una versión
//! y arma el comando `java …` que abre Minecraft.

use crate::download::{self, DlTask, fetch_json, http};
use crate::instances::{self, Instance, Settings};
use crate::java;
use crate::loader;
use crate::mojang::*;
use anyhow::{Context, Result, anyhow, bail};
use serde::Serialize;
use std::collections::{HashMap, HashSet};
use std::path::{Path, PathBuf};
use std::process::Stdio;
use std::sync::{Arc, Mutex};
use tauri::{AppHandle, Emitter};
use tokio::io::{AsyncBufReadExt, AsyncRead, BufReader};
use tokio::sync::oneshot;

/// Lleva la cuenta de qué instancias están preparando o jugando.
#[derive(Default)]
pub struct Runner {
    running: Mutex<HashMap<String, oneshot::Sender<()>>>,
    busy: Mutex<HashSet<String>>,
    /// Solo una preparación a la vez: dos instancias pueden compartir
    /// librerías, recursos y Java, y no deben escribir el mismo archivo a la vez.
    pub prepare_lock: tokio::sync::Mutex<()>,
}

impl Runner {
    pub fn is_active(&self, id: &str) -> bool {
        self.running.lock().unwrap().contains_key(id) || self.busy.lock().unwrap().contains(id)
    }
    pub fn set_busy(&self, id: &str, busy: bool) {
        let mut set = self.busy.lock().unwrap();
        if busy {
            set.insert(id.to_string());
        } else {
            set.remove(id);
        }
    }
    pub fn stop(&self, id: &str) -> bool {
        match self.running.lock().unwrap().remove(id) {
            Some(tx) => tx.send(()).is_ok(),
            None => false,
        }
    }
    pub fn running_ids(&self) -> Vec<String> {
        self.running.lock().unwrap().keys().cloned().collect()
    }
}

/// Cuenta premium verificada con la que se abre el juego.
/// TiquiLauncher no tiene modo sin cuenta: solo se juega con Minecraft comprado.
pub struct LaunchAuth {
    pub name: String,
    pub uuid: String,
    pub token: String,
}

pub struct Prepared {
    java: PathBuf,
    args: Vec<String>,
    game_dir: PathBuf,
}

#[derive(Clone, Serialize)]
struct GameLog<'a> {
    instance: &'a str,
    line: String,
}

#[derive(Clone, Serialize)]
struct GameState<'a> {
    instance: &'a str,
    running: bool,
    code: Option<i32>,
}

pub async fn load_manifest(root: &Path) -> Result<VersionManifest> {
    let cache = root.join("versions").join("version_manifest_v2.json");
    match fetch_json::<VersionManifest>(MANIFEST_URL).await {
        Ok(m) => {
            if let Some(p) = cache.parent() {
                let _ = tokio::fs::create_dir_all(p).await;
            }
            let _ = tokio::fs::write(&cache, serde_json::to_vec(&m)?).await;
            Ok(m)
        }
        // Sin internet: usamos la última lista guardada.
        Err(e) => {
            let bytes = tokio::fs::read(&cache).await.map_err(|_| e)?;
            Ok(serde_json::from_slice(&bytes)?)
        }
    }
}

pub(crate) async fn load_version_json(root: &Path, id: &str) -> Result<VersionJson> {
    let path = root.join("versions").join(id).join(format!("{id}.json"));
    if let Ok(bytes) = tokio::fs::read(&path).await {
        if let Ok(v) = serde_json::from_slice::<VersionJson>(&bytes) {
            return Ok(v);
        }
    }
    let manifest = load_manifest(root).await?;
    let entry = manifest
        .versions
        .iter()
        .find(|v| v.id == id)
        .ok_or_else(|| anyhow!(tr!("La versión {id} no existe", "Version {id} doesn't exist")))?;
    let bytes = http().get(&entry.url).send().await?.error_for_status()?.bytes().await?;
    let v: VersionJson = serde_json::from_slice(&bytes).context(crate::i18n::t("JSON de versión inválido", "Invalid version JSON"))?;
    tokio::fs::create_dir_all(path.parent().unwrap()).await?;
    tokio::fs::write(&path, &bytes).await?;
    Ok(v)
}

/// Saca los .dll / .so / .dylib de los jars de natives a una carpeta.
fn extract_natives(jars: &[PathBuf], dest: &Path) -> Result<()> {
    std::fs::create_dir_all(dest)?;
    for jar in jars {
        let file = std::fs::File::open(jar).with_context(|| tr!("No se pudo abrir {}", "Couldn't open {}", jar.display()))?;
        let mut zip = zip::ZipArchive::new(file)?;
        for i in 0..zip.len() {
            let mut entry = zip.by_index(i)?;
            let name = entry.name().to_string();
            if name.starts_with("META-INF") || entry.is_dir() {
                continue;
            }
            let is_lib = [".dll", ".so", ".dylib", ".jnilib"].iter().any(|ext| name.ends_with(ext));
            if !is_lib {
                continue;
            }
            let Some(file_name) = Path::new(&name).file_name() else { continue };
            let out = dest.join(file_name);
            if out.exists() {
                continue;
            }
            let mut f = std::fs::File::create(&out)?;
            std::io::copy(&mut entry, &mut f)?;
        }
    }
    Ok(())
}

fn path_str(p: &Path) -> String {
    p.to_string_lossy().into_owned()
}

/// `grupo:artefacto[:clasificador]`, para no cargar dos versiones de la misma librería.
fn lib_key(name: &str) -> String {
    let p: Vec<&str> = name.split(':').collect();
    match p.get(3) {
        Some(c) => format!("{}:{}:{c}", p[0], p.get(1).unwrap_or(&"")),
        None => format!("{}:{}", p[0], p.get(1).unwrap_or(&"")),
    }
}

pub async fn prepare(
    app: &AppHandle,
    root: &Path,
    inst: &Instance,
    settings: &Settings,
    auth: &LaunchAuth,
) -> Result<Prepared> {
    let id = inst.id.as_str();
    download::emit_progress(app, id, crate::i18n::t("Leyendo versión", "Reading version"), 0, 0);
    let mut v = load_version_json(root, &inst.version).await?;

    // Java (antes que el cargador: el instalador de Forge/NeoForge lo necesita).
    let java = match settings.java_path.as_deref().map(str::trim).filter(|s| !s.is_empty()) {
        Some(custom) => PathBuf::from(custom),
        None => {
            let component = v
                .java_version
                .as_ref()
                .map(|j| j.component.clone())
                .unwrap_or_else(|| "jre-legacy".into());
            java::ensure_runtime(app, root, id, &component).await?
        }
    };

    // Cargador de mods: su perfil cambia la clase principal y añade librerías y argumentos.
    let mut loader_jvm: Vec<String> = Vec::new();
    if inst.loader != "vanilla" {
        download::emit_progress(app, id, crate::i18n::t("Preparando cargador de mods", "Preparing mod loader"), 0, 0);
        let lv = inst
            .loader_version
            .clone()
            .ok_or_else(|| anyhow!(tr!("La instancia no tiene versión de {}", "The instance has no {} version", inst.loader)))?;
        if loader::uses_installer(&inst.loader) {
            loader::ensure_installed(app, id, root, &inst.loader, &inst.version, &lv, &java).await?;
        }
        let profile = loader::load_profile(root, &inst.loader, &inst.version, &lv).await?;
        let keys: HashSet<String> = profile.libraries.iter().map(|l| lib_key(&l.name)).collect();
        v.libraries.retain(|l| !keys.contains(&lib_key(&l.name)));
        let mut libs = profile.libraries;
        libs.append(&mut v.libraries);
        v.libraries = libs;
        v.main_class = profile.main_class;
        if let Some(pa) = profile.arguments {
            match v.arguments.as_mut() {
                Some(a) => {
                    a.jvm.extend(pa.jvm);
                    a.game.extend(pa.game);
                }
                None => {
                    loader_jvm.extend(pa.jvm.iter().flat_map(|x| x.values()));
                    let extra: Vec<String> = pa.game.iter().flat_map(|x| x.values()).collect();
                    if let Some(s) = v.minecraft_arguments.as_mut() {
                        for e in extra {
                            s.push(' ');
                            s.push_str(&e);
                        }
                    }
                }
            }
        }
    }

    let ver_dir = root.join("versions").join(&v.id);
    let lib_dir = root.join("libraries");
    let assets_dir = root.join("assets");
    // Legacy Fabric trae su propio LWJGL 2: sus natives no se mezclan con los de vanilla.
    let natives_dir = ver_dir.join(if loader::is_legacy_fabric(&inst.loader, &inst.version) { "natives-legacyfabric" } else { "natives" });
    let game_dir = instances::instance_dir(root, id)?;
    tokio::fs::create_dir_all(&game_dir).await?;
    // Capas de TiquiLauncher: pone o quita el mod TiquiCapes según el ajuste y la versión.
    crate::capes::sync_mod(&game_dir, inst, settings.capes)?;
    // TiquiClient: su jar, Fabric API y (la primera vez) los mods de FPS Boost.
    crate::tiquiclient::sync(app, root, inst, &game_dir).await?;

    // 1. Juego + librerías
    let client_jar = ver_dir.join(format!("{}.jar", v.id));
    let mut tasks = vec![DlTask {
        url: v.downloads.client.url.clone(),
        path: client_jar.clone(),
        sha1: v.downloads.client.sha1.clone(),
        size: v.downloads.client.size,
    }];
    let mut classpath: Vec<PathBuf> = Vec::new();
    let mut native_jars: Vec<PathBuf> = Vec::new();

    for lib in &v.libraries {
        if !rules_allow(lib.rules.as_ref()) {
            continue;
        }
        let parts: Vec<&str> = lib.name.split(':').collect();
        let modern_native = parts.len() >= 4 && parts[3].starts_with("natives-");
        if modern_native && !native_classifier_ok(parts[3]) {
            continue;
        }

        match lib.downloads.as_ref().and_then(|d| d.artifact.as_ref()) {
            Some(art) => {
                let rel = art
                    .path
                    .clone()
                    .or_else(|| maven_path(&lib.name))
                    .ok_or_else(|| anyhow!(tr!("Librería sin ruta: {}", "Library without a path: {}", lib.name)))?;
                let p = lib_dir.join(rel);
                if art.url.is_empty() {
                    // Generada por el instalador de Forge/NeoForge (el juego parcheado).
                    if !p.exists() {
                        bail!(tr!("Falta {}; vuelve a abrir la instancia para reinstalar {}", "{} is missing; open the instance again to reinstall {}", lib.name, loader::display_name(&inst.loader)));
                    }
                } else {
                    tasks.push(DlTask {
                        url: art.url.clone(),
                        path: p.clone(),
                        sha1: art.sha1.clone(),
                        size: art.size,
                    });
                }
                if modern_native {
                    native_jars.push(p.clone());
                }
                classpath.push(p);
            }
            // Librerías estilo Maven (las que añaden Fabric/Quilt).
            // Las que solo traen natives (lwjgl-platform) no tienen jar principal.
            None if lib.downloads.is_none() && lib.natives.is_none() => {
                if let Some(rel) = maven_path(&lib.name) {
                    let base = lib.url.as_deref().unwrap_or(LIBRARIES_URL).trim_end_matches('/');
                    let p = lib_dir.join(&rel);
                    tasks.push(DlTask {
                        url: format!("{base}/{rel}"),
                        path: p.clone(),
                        sha1: lib.sha1.clone(),
                        size: lib.size,
                    });
                    classpath.push(p);
                }
            }
            None => {}
        }

        // Natives formato antiguo (antes de 1.19).
        if let Some(classifier) = lib.natives.as_ref().and_then(|n| n.get(os_name())) {
            let classifier = classifier.replace("${arch}", if cfg!(target_pointer_width = "64") { "64" } else { "32" });
            let art = lib
                .downloads
                .as_ref()
                .and_then(|d| d.classifiers.as_ref())
                .and_then(|c| c.get(&classifier));
            if let Some(art) = art {
                let rel = art
                    .path
                    .clone()
                    .or_else(|| maven_path(&format!("{}:{classifier}", lib.name)))
                    .ok_or_else(|| anyhow!(tr!("Native sin ruta: {}", "Native without a path: {}", lib.name)))?;
                let p = lib_dir.join(rel);
                tasks.push(DlTask {
                    url: art.url.clone(),
                    path: p.clone(),
                    sha1: art.sha1.clone(),
                    size: art.size,
                });
                native_jars.push(p);
            } else if let (None, Some(url), Some(rel)) = (lib.downloads.as_ref(), lib.url.as_deref(), maven_path(&format!("{}:{classifier}", lib.name))) {
                // Estilo Maven (Legacy Fabric): el clasificador se arma con el nombre.
                let p = lib_dir.join(&rel);
                tasks.push(DlTask { url: format!("{}/{rel}", url.trim_end_matches('/')), path: p.clone(), sha1: None, size: None });
                native_jars.push(p);
            }
        }
    }

    // Config de logs oficial (incluye el parche contra Log4Shell).
    let mut log_arg = None;
    if let Some(cfg) = v.logging.as_ref().and_then(|l| l.client.as_ref()) {
        let p = assets_dir.join("log_configs").join(&cfg.file.id);
        tasks.push(DlTask {
            url: cfg.file.url.clone(),
            path: p.clone(),
            sha1: cfg.file.sha1.clone(),
            size: cfg.file.size,
        });
        log_arg = Some(cfg.argument.replace("${path}", &path_str(&p)));
    }

    download::download_all(app, id, crate::i18n::t("Descargando juego y librerías", "Downloading game and libraries"), tasks).await?;

    // 2. Recursos (sonidos, idiomas…)
    let idx_path = assets_dir.join("indexes").join(format!("{}.json", v.asset_index.id));
    download::download_all(
        app,
        id,
        crate::i18n::t("Índice de recursos", "Asset index"),
        vec![DlTask {
            url: v.asset_index.url.clone(),
            path: idx_path.clone(),
            sha1: v.asset_index.sha1.clone(),
            size: v.asset_index.size,
        }],
    )
    .await?;
    let index: AssetIndex = serde_json::from_slice(&tokio::fs::read(&idx_path).await?)?;
    let asset_tasks = index
        .objects
        .values()
        .map(|o| {
            let prefix = &o.hash[..2];
            DlTask {
                url: format!("{RESOURCES_URL}/{prefix}/{}", o.hash),
                path: assets_dir.join("objects").join(prefix).join(&o.hash),
                sha1: Some(o.hash.clone()),
                size: Some(o.size),
            }
        })
        .collect();
    download::download_all(app, id, crate::i18n::t("Descargando recursos", "Downloading assets"), asset_tasks).await?;

    // Versiones muy antiguas esperan los recursos con su nombre original.
    let mut game_assets = assets_dir.clone();
    if index.is_virtual || index.map_to_resources {
        let target = if index.map_to_resources {
            game_dir.join("resources")
        } else {
            assets_dir.join("virtual").join(&v.asset_index.id)
        };
        for (name, o) in &index.objects {
            let dst = target.join(name);
            if !dst.exists() {
                if let Some(parent) = dst.parent() {
                    tokio::fs::create_dir_all(parent).await?;
                }
                let src = assets_dir.join("objects").join(&o.hash[..2]).join(&o.hash);
                tokio::fs::copy(&src, &dst).await?;
            }
        }
        game_assets = target;
    }

    // 4. Natives
    download::emit_progress(app, id, crate::i18n::t("Preparando natives", "Preparing natives"), 0, 0);
    let nd = natives_dir.clone();
    tokio::task::spawn_blocking(move || extract_natives(&native_jars, &nd)).await??;

    // 5. Argumentos
    let sep = if cfg!(windows) { ";" } else { ":" };
    let mut seen = HashSet::new();
    let mut cp: Vec<String> = classpath
        .iter()
        .map(|p| path_str(p))
        .filter(|p| seen.insert(p.clone()))
        .collect();
    cp.push(path_str(&client_jar));

    let vars: Vec<(&str, String)> = vec![
        ("auth_player_name", auth.name.clone()),
        ("version_name", v.id.clone()),
        ("game_directory", path_str(&game_dir)),
        ("assets_root", path_str(&assets_dir)),
        ("game_assets", path_str(&game_assets)),
        ("assets_index_name", v.asset_index.id.clone()),
        ("auth_uuid", auth.uuid.clone()),
        ("auth_access_token", auth.token.clone()),
        ("auth_session", auth.token.clone()),
        ("clientid", String::new()),
        ("auth_xuid", String::new()),
        ("user_type", "msa".into()),
        ("version_type", v.kind.clone()),
        ("user_properties", "{}".into()),
        ("natives_directory", path_str(&natives_dir)),
        ("launcher_name", "TiquiLauncher".into()),
        ("launcher_version", env!("CARGO_PKG_VERSION").into()),
        ("classpath", cp.join(sep)),
        ("classpath_separator", sep.into()),
        ("library_directory", path_str(&lib_dir)),
    ];
    let subst = |s: &str| {
        let mut out = s.to_string();
        for (k, val) in &vars {
            out = out.replace(&format!("${{{k}}}"), val);
        }
        out
    };

    let mut args: Vec<String> = vec![
        format!("-Xmx{}M", settings.ram_mb),
        "-XX:+UnlockExperimentalVMOptions".into(),
        "-XX:+UseG1GC".into(),
        "-XX:G1NewSizePercent=20".into(),
        "-XX:G1ReservePercent=20".into(),
        "-XX:MaxGCPauseMillis=50".into(),
        "-XX:G1HeapRegionSize=32M".into(),
    ];
    match &v.arguments {
        Some(a) => args.extend(a.jvm.iter().flat_map(|x| x.values())),
        None => args.extend([
            "-Djava.library.path=${natives_directory}".to_string(),
            "-cp".into(),
            "${classpath}".into(),
        ]),
    }
    args.extend(loader_jvm);
    // Solo en desarrollo: el mod TiquiCapes usa el mismo servidor de prueba que el launcher.
    #[cfg(debug_assertions)]
    if let Ok(base) = std::env::var("TIQUI_CAPES_API") {
        args.push(format!("-Dtiquicapes.api={base}"));
    }
    if let Some(l) = log_arg {
        args.push(l);
    }
    args.push(v.main_class.clone());
    match (&v.arguments, &v.minecraft_arguments) {
        (Some(a), _) => args.extend(a.game.iter().flat_map(|x| x.values())),
        (None, Some(s)) => args.extend(s.split_whitespace().map(String::from)),
        _ => {}
    }
    let args = args.iter().map(|a| subst(a)).collect();

    Ok(Prepared { java, args, game_dir })
}

/// Minecraft escribe sus logs en XML (log4j) cuando usa la config oficial.
/// Esto lo convierte a líneas legibles: `[hora] [hilo/NIVEL] mensaje`.
#[derive(Default)]
struct Log4jParser {
    prefix: String,
    in_cdata: bool,
}

fn xml_attr<'a>(line: &'a str, name: &str) -> Option<&'a str> {
    let key = format!("{name}=\"");
    let start = line.find(&key)? + key.len();
    let end = line[start..].find('"')? + start;
    Some(&line[start..end])
}

impl Log4jParser {
    fn feed(&mut self, raw: &str) -> Option<String> {
        if self.in_cdata {
            return match raw.find("]]>") {
                Some(end) => {
                    self.in_cdata = false;
                    let text = &raw[..end];
                    (!text.trim().is_empty()).then(|| text.to_string())
                }
                None => Some(raw.to_string()),
            };
        }
        let line = raw.trim();
        if line.starts_with("<log4j:Event") {
            let level = xml_attr(line, "level").unwrap_or("INFO");
            let thread = xml_attr(line, "thread").unwrap_or("main");
            self.prefix = format!("[{thread}/{level}]");
            return None;
        }
        if let Some(start) = line.find("<![CDATA[") {
            let rest = &line[start + 9..];
            return match rest.find("]]>") {
                Some(end) => Some(format!("{} {}", self.prefix, &rest[..end])),
                None => {
                    self.in_cdata = true;
                    Some(format!("{} {}", self.prefix, rest))
                }
            };
        }
        if line.starts_with('<') || line.is_empty() {
            return None;
        }
        Some(raw.to_string())
    }
}

fn pipe_logs<R: AsyncRead + Unpin + Send + 'static>(app: AppHandle, instance: String, reader: R) {
    tauri::async_runtime::spawn(async move {
        let mut reader = BufReader::new(reader);
        let mut parser = Log4jParser::default();
        let mut buf = Vec::new();
        loop {
            buf.clear();
            match reader.read_until(b'\n', &mut buf).await {
                Ok(0) | Err(_) => break,
                Ok(_) => {
                    let raw = String::from_utf8_lossy(&buf);
                    if let Some(line) = parser.feed(raw.trim_end()) {
                        let _ = app.emit("game-log", GameLog { instance: &instance, line });
                    }
                }
            }
        }
    });
}

pub fn spawn(app: AppHandle, runner: Arc<Runner>, instance: String, prep: Prepared) -> Result<()> {
    let mut cmd = tokio::process::Command::new(&prep.java);
    cmd.args(&prep.args)
        .current_dir(&prep.game_dir)
        .stdin(Stdio::null())
        .stdout(Stdio::piped())
        .stderr(Stdio::piped());
    #[cfg(windows)]
    cmd.creation_flags(0x0800_0000); // CREATE_NO_WINDOW

    let mut child = cmd
        .spawn()
        .with_context(|| tr!("No se pudo ejecutar Java ({})", "Couldn't run Java ({})", prep.java.display()))?;

    pipe_logs(app.clone(), instance.clone(), child.stdout.take().unwrap());
    pipe_logs(app.clone(), instance.clone(), child.stderr.take().unwrap());

    let (tx, rx) = oneshot::channel();
    runner.running.lock().unwrap().insert(instance.clone(), tx);
    let _ = app.emit("game-state", GameState { instance: &instance, running: true, code: None });

    tauri::async_runtime::spawn(async move {
        let code = tokio::select! {
            status = child.wait() => status.ok().and_then(|s| s.code()),
            _ = rx => { let _ = child.kill().await; None }
        };
        runner.running.lock().unwrap().remove(&instance);
        let _ = app.emit("game-state", GameState { instance: &instance, running: false, code });
    });
    Ok(())
}
