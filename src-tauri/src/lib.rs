// Primero: la macro tr! la usan los demás módulos.
#[macro_use]
mod i18n;
mod auth;
mod capes;
mod curseforge;
mod download;
mod instances;
mod java;
mod launch;
mod loader;
mod modpack;
mod modrinth;
mod mojang;
mod namemc;
mod skins;
mod textures;
mod tiquiclient;

use auth::{Account, AuthState, DeviceCode};
use instances::{Instance, Settings};
use launch::{LaunchAuth, Runner};
use mojang::ManifestEntry;
use serde::Serialize;
use std::collections::HashMap;
use std::path::PathBuf;
use std::sync::Arc;
use tauri::{AppHandle, Manager, State};
use tauri_plugin_opener::OpenerExt;

type CmdResult<T> = Result<T, String>;

fn err(e: anyhow::Error) -> String {
    format!("{e:#}")
}

/// Carpeta de datos del launcher (en Windows: %APPDATA%\com.tiquilauncher.app).
fn root(app: &AppHandle) -> CmdResult<PathBuf> {
    app.path().app_data_dir().map_err(|e| e.to_string())
}

// ---------- Información general ----------

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
struct AppInfo {
    version: &'static str,
    /// true si esta compilación trae la API key de CurseForge.
    curseforge: bool,
}

#[tauri::command]
fn app_info() -> AppInfo {
    AppInfo {
        version: env!("CARGO_PKG_VERSION"),
        curseforge: curseforge::enabled(),
    }
}

// ---------- Versiones e instancias ----------

#[tauri::command]
async fn get_versions(app: AppHandle, snapshots: bool) -> CmdResult<Vec<ManifestEntry>> {
    let manifest = launch::load_manifest(&root(&app)?).await.map_err(err)?;
    Ok(manifest
        .versions
        .into_iter()
        .filter(|v| v.kind == "release" || (snapshots && v.kind == "snapshot"))
        .collect())
}

/// Versiones de Minecraft disponibles para un cargador de mods.
#[tauri::command]
async fn loader_versions(app: AppHandle, loader: String) -> CmdResult<Vec<String>> {
    let all: Vec<String> = launch::load_manifest(&root(&app)?).await.map_err(err)?.versions.into_iter().map(|v| v.id).collect();
    loader::supported_versions(&loader, &all).await.map_err(err)
}

#[tauri::command]
fn list_instances(app: AppHandle) -> CmdResult<Vec<Instance>> {
    instances::list(&root(&app)?).map_err(err)
}

#[tauri::command]
async fn create_instance(
    app: AppHandle,
    name: String,
    version: String,
    loader: String,
    client: Option<String>,
) -> CmdResult<Instance> {
    if let Some(c) = client.as_deref() {
        if c != tiquiclient::ID || loader != "fabric" {
            return Err(crate::i18n::t("Cliente no soportado", "Unsupported client").into());
        }
        if !tiquiclient::is_supported(&version) {
            return Err(crate::i18n::t(
                "TiquiClient no está disponible para esta versión de Minecraft",
                "TiquiClient isn't available for this Minecraft version",
            )
            .into());
        }
    }
    let loader_version = match loader.as_str() {
        "vanilla" => None,
        "fabric" | "quilt" | "forge" | "neoforge" => Some(loader::latest_version(&loader, &version).await.map_err(err)?),
        _ => return Err(crate::i18n::t("Cargador no soportado", "Unsupported mod loader").into()),
    };
    let root = root(&app)?;
    let mut inst = instances::create(&root, &name, &version, &loader, loader_version, None).map_err(err)?;
    if client.is_some() {
        inst.client = client;
        instances::save(&root, &inst).map_err(err)?;
    }
    Ok(inst)
}

#[tauri::command]
fn tiquiclient_versions() -> Vec<String> {
    tiquiclient::supported_versions()
}

#[tauri::command]
fn delete_instance(app: AppHandle, runner: State<'_, Arc<Runner>>, id: String) -> CmdResult<()> {
    if runner.is_active(&id) {
        return Err(crate::i18n::t("Cierra el juego antes de eliminar la instancia", "Close the game before deleting the instance").into());
    }
    instances::delete(&root(&app)?, &id).map_err(err)
}

#[tauri::command]
fn open_instance_folder(app: AppHandle, id: String) -> CmdResult<()> {
    let dir = instances::instance_dir(&root(&app)?, &id).map_err(err)?;
    std::fs::create_dir_all(&dir).map_err(|e| e.to_string())?;
    app.opener()
        .open_path(dir.to_string_lossy(), None::<&str>)
        .map_err(|e| e.to_string())
}

// ---------- Íconos de instancias ----------

/// Texturas del juego (bloques, objetos, mobs) leídas del client.jar del jugador.
#[tauri::command]
async fn game_textures(app: AppHandle, paths: Vec<String>) -> CmdResult<HashMap<String, String>> {
    if paths.len() > 400 {
        return Err(crate::i18n::t("Demasiadas texturas", "Too many textures").into());
    }
    let root = root(&app)?;
    let jar = textures::client_jar(&app, &root).await.map_err(err)?;
    tauri::async_runtime::spawn_blocking(move || textures::read(&jar, &paths))
        .await
        .map_err(|e| e.to_string())?
        .map_err(err)
}

#[tauri::command]
fn read_image_file(path: String) -> CmdResult<String> {
    textures::read_image(&path).map_err(err)
}

/// Guarda el ícono de una instancia (PNG pequeño en data URL) o lo quita con None.
#[tauri::command]
fn set_instance_icon(app: AppHandle, id: String, data: Option<String>) -> CmdResult<Instance> {
    if let Some(d) = &data {
        if !d.starts_with("data:image/png;base64,") || d.len() > 300_000 {
            return Err(crate::i18n::t("Ícono inválido", "Invalid icon").into());
        }
    }
    let root = root(&app)?;
    let mut inst = instances::get(&root, &id).map_err(err)?;
    inst.icon_data = data;
    instances::save(&root, &inst).map_err(err)?;
    Ok(inst)
}

/// Memoria y Java de una instancia (None = los ajustes generales).
#[tauri::command]
fn set_instance_java(app: AppHandle, id: String, ram_mb: Option<u32>, java_path: Option<String>, java_args: Option<String>) -> CmdResult<Instance> {
    instances::set_java(&root(&app)?, &id, ram_mb, java_path, java_args).map_err(err)
}

#[tauri::command]
fn get_settings(app: AppHandle) -> CmdResult<Settings> {
    Ok(instances::load_settings(&root(&app)?))
}

#[tauri::command]
fn set_language(lang: String) {
    i18n::set(&lang);
}

#[tauri::command]
fn save_settings(app: AppHandle, settings: Settings) -> CmdResult<()> {
    instances::save_settings(&root(&app)?, &settings).map_err(err)
}

// ---------- Jugar ----------

#[tauri::command]
fn running_instances(runner: State<'_, Arc<Runner>>) -> Vec<String> {
    runner.running_ids()
}

#[tauri::command]
fn stop_instance(runner: State<'_, Arc<Runner>>, id: String) -> bool {
    runner.stop(&id)
}

#[tauri::command]
async fn launch_instance(
    app: AppHandle,
    runner: State<'_, Arc<Runner>>,
    auth_state: State<'_, Arc<AuthState>>,
    id: String,
) -> CmdResult<()> {
    if runner.is_active(&id) {
        return Err(crate::i18n::t("Esta instancia ya se está ejecutando", "This instance is already running").into());
    }
    let runner = runner.inner().clone();
    let auth_state = auth_state.inner().clone();
    runner.set_busy(&id, true);
    let result = async {
        let root = root(&app)?;
        let inst = instances::get(&root, &id).map_err(err)?;
        let settings = instances::effective(&inst, &instances::load_settings(&root));

        // Solo cuentas premium: sesión de Microsoft válida con Minecraft comprado.
        // No existe modo sin cuenta (ni siquiera en desarrollo) para no promover la piratería.
        let s = auth::session(&auth_state, &root).await.map_err(err)?;
        let launch_auth = LaunchAuth {
            name: s.account.name,
            uuid: s.account.uuid,
            token: s.token,
        };

        let prepared = {
            let _guard = runner.prepare_lock.lock().await;
            launch::prepare(&app, &root, &inst, &settings, &launch_auth).await.map_err(err)?
        };
        // Se vuelve a leer: pudo cambiar (ícono, memoria) mientras se preparaba el juego.
        let mut inst = instances::get(&root, &id).map_err(err)?;
        inst.last_played = Some(instances::now());
        instances::save(&root, &inst).map_err(err)?;
        launch::spawn(app.clone(), runner.clone(), id.clone(), prepared).map_err(err)
    }
    .await;
    runner.set_busy(&id, false);
    result
}

// ---------- Cuenta de Microsoft ----------

#[tauri::command]
fn get_account(app: AppHandle) -> CmdResult<Option<Account>> {
    Ok(auth::saved_account(&root(&app)?))
}

#[tauri::command]
async fn login_start(app: AppHandle, auth_state: State<'_, Arc<AuthState>>) -> CmdResult<DeviceCode> {
    let root = root(&app)?;
    auth::start(app, auth_state.inner().clone(), root).await.map_err(err)
}

#[tauri::command]
fn login_cancel(auth_state: State<'_, Arc<AuthState>>) {
    auth::cancel(&auth_state);
}

#[tauri::command]
fn logout(app: AppHandle, auth_state: State<'_, Arc<AuthState>>) -> CmdResult<()> {
    auth::logout(&auth_state, &root(&app)?);
    Ok(())
}

// ---------- Skins ----------

#[tauri::command]
async fn skin_profile(app: AppHandle, auth_state: State<'_, Arc<AuthState>>) -> CmdResult<skins::SkinProfile> {
    skins::profile(&auth_state, &root(&app)?).await.map_err(err)
}

#[tauri::command]
fn skin_read_file(path: String) -> CmdResult<String> {
    skins::read_file(&path).map(|(_, url)| url).map_err(err)
}

#[tauri::command]
async fn skin_upload(
    app: AppHandle,
    auth_state: State<'_, Arc<AuthState>>,
    path: String,
    variant: String,
    save_as: Option<String>,
) -> CmdResult<skins::SkinProfile> {
    let root = root(&app)?;
    let (bytes, _) = skins::read_file(&path).map_err(err)?;
    if let Some(name) = save_as {
        skins::library_add(&root, &bytes, &name, &variant).map_err(err)?;
    }
    skins::upload(&auth_state, &root, bytes, &variant).await.map_err(err)
}

#[tauri::command]
async fn skin_use_library(
    app: AppHandle,
    auth_state: State<'_, Arc<AuthState>>,
    id: String,
) -> CmdResult<skins::SkinProfile> {
    let root = root(&app)?;
    let (bytes, variant) = skins::library_bytes(&root, &id).map_err(err)?;
    skins::upload(&auth_state, &root, bytes, &variant).await.map_err(err)
}

// ---------- Capas de TiquiLauncher ----------

#[tauri::command]
async fn capes_catalog() -> CmdResult<Vec<capes::Cape>> {
    capes::catalog().await.map_err(err)
}

#[tauri::command]
async fn capes_frames(id: String) -> CmdResult<String> {
    capes::frames(&id).await.map_err(err)
}

#[tauri::command]
async fn capes_current(app: AppHandle) -> CmdResult<Option<String>> {
    let Some(acc) = auth::saved_account(&root(&app)?) else { return Ok(None) };
    capes::current(&acc.uuid).await.map_err(err)
}

#[tauri::command]
async fn capes_set(app: AppHandle, auth_state: State<'_, Arc<AuthState>>, cape: Option<String>) -> CmdResult<Option<String>> {
    capes::set(&auth_state, &root(&app)?, cape).await.map_err(err)
}

#[tauri::command]
async fn wings_catalog() -> CmdResult<Vec<capes::Wing>> {
    capes::wing_catalog().await.map_err(err)
}

#[tauri::command]
async fn wings_current(app: AppHandle) -> CmdResult<Option<String>> {
    let Some(acc) = auth::saved_account(&root(&app)?) else { return Ok(None) };
    capes::current_wings(&acc.uuid).await.map_err(err)
}

#[tauri::command]
async fn wings_set(app: AppHandle, auth_state: State<'_, Arc<AuthState>>, wings: Option<String>) -> CmdResult<Option<String>> {
    capes::set_wings(&auth_state, &root(&app)?, wings).await.map_err(err)
}

#[tauri::command]
async fn pets_catalog() -> CmdResult<capes::PetCatalog> {
    capes::pet_catalog().await.map_err(err)
}

#[tauri::command]
async fn pets_model(id: String, accessory: bool) -> CmdResult<capes::HatModel> {
    capes::pet_model(&id, accessory).await.map_err(err)
}

#[tauri::command]
async fn pets_current(app: AppHandle) -> CmdResult<Option<String>> {
    let Some(acc) = auth::saved_account(&root(&app)?) else { return Ok(None) };
    capes::current_pet(&acc.uuid).await.map_err(err)
}

#[tauri::command]
async fn pets_set(app: AppHandle, auth_state: State<'_, Arc<AuthState>>, pet: Option<String>) -> CmdResult<Option<String>> {
    capes::set_pet(&auth_state, &root(&app)?, pet).await.map_err(err)
}

#[tauri::command]
async fn world(country: String) -> CmdResult<capes::World> {
    capes::world(&country).await.map_err(err)
}

#[tauri::command]
async fn hats_catalog() -> CmdResult<Vec<capes::Hat>> {
    capes::hat_catalog().await.map_err(err)
}

#[tauri::command]
async fn hats_model(id: String) -> CmdResult<capes::HatModel> {
    capes::hat_model(&id).await.map_err(err)
}

#[tauri::command]
async fn hats_current(app: AppHandle) -> CmdResult<Option<String>> {
    let Some(acc) = auth::saved_account(&root(&app)?) else { return Ok(None) };
    capes::current_hat(&acc.uuid).await.map_err(err)
}

#[tauri::command]
async fn hats_set(app: AppHandle, auth_state: State<'_, Arc<AuthState>>, hat: Option<String>) -> CmdResult<Option<String>> {
    capes::set_hat(&auth_state, &root(&app)?, hat).await.map_err(err)
}

#[tauri::command]
async fn partners_list() -> CmdResult<Vec<capes::Partner>> {
    capes::partners().await.map_err(err)
}

#[tauri::command]
async fn partners_claims(app: AppHandle) -> CmdResult<Vec<String>> {
    let Some(acc) = auth::saved_account(&root(&app)?) else { return Ok(vec![]) };
    capes::claims(&acc.uuid).await.map_err(err)
}

#[tauri::command]
async fn partners_claim(app: AppHandle, auth_state: State<'_, Arc<AuthState>>, partner: String) -> CmdResult<Vec<String>> {
    capes::claim(&auth_state, &root(&app)?, partner).await.map_err(err)
}

#[tauri::command]
fn capes_versions() -> Vec<String> {
    capes::supported_versions()
}

// En Windows, crear una ventana desde un comando síncrono la deja en blanco: tiene que ser async.
#[tauri::command]
async fn namemc_open(app: AppHandle) -> CmdResult<()> {
    namemc::open_window(&app).map_err(err)
}

/// Recibe un enlace de NameMC (skin o perfil), un nombre de jugador o una referencia
/// ("skin:<hash>" / "player:<nombre>") y devuelve la skin para la vista previa.
#[tauri::command]
async fn namemc_preview(link: String) -> CmdResult<namemc::NamemcSkin> {
    let pick = namemc::Pick::from_ref(&link).or_else(|_| namemc::parse_link(&link)).map_err(err)?;
    namemc::preview(pick).await.map_err(err)
}

#[tauri::command]
async fn namemc_apply(
    app: AppHandle,
    auth_state: State<'_, Arc<AuthState>>,
    reference: String,
    variant: String,
    save_as: Option<String>,
) -> CmdResult<skins::SkinProfile> {
    let root = root(&app)?;
    let pick = namemc::Pick::from_ref(&reference).map_err(err)?;
    let (bytes, _, _) = namemc::download(&pick).await.map_err(err)?;
    if let Some(name) = save_as {
        skins::library_add(&root, &bytes, &name, &variant).map_err(err)?;
    }
    skins::upload(&auth_state, &root, bytes, &variant).await.map_err(err)
}

#[tauri::command]
async fn skin_reset(app: AppHandle, auth_state: State<'_, Arc<AuthState>>) -> CmdResult<skins::SkinProfile> {
    skins::reset(&auth_state, &root(&app)?).await.map_err(err)
}

#[tauri::command]
async fn cape_set(
    app: AppHandle,
    auth_state: State<'_, Arc<AuthState>>,
    id: Option<String>,
) -> CmdResult<skins::SkinProfile> {
    skins::set_cape(&auth_state, &root(&app)?, id).await.map_err(err)
}

#[tauri::command]
fn skin_library(app: AppHandle) -> CmdResult<Vec<skins::LibrarySkin>> {
    Ok(skins::library_list(&root(&app)?))
}

#[tauri::command]
fn skin_library_delete(app: AppHandle, id: String) -> CmdResult<()> {
    skins::library_delete(&root(&app)?, &id).map_err(err)
}

// ---------- Modrinth y CurseForge ----------

/// `source`: "modrinth" o "curseforge". Ambos devuelven el mismo formato.
#[tauri::command]
async fn mr_search(
    source: String,
    query: String,
    kind: String,
    game_version: Option<String>,
    loader: Option<String>,
    index: String,
    offset: u32,
) -> CmdResult<serde_json::Value> {
    let (gv, ld) = (game_version.as_deref(), loader.as_deref());
    match source.as_str() {
        "curseforge" => curseforge::search(&query, &kind, gv, ld, &index, offset).await,
        _ => modrinth::search(&query, &kind, gv, ld, &index, offset).await,
    }
    .map_err(err)
}

/// Los proyectos de CurseForge llegan con el prefijo "cf:".
#[tauri::command]
async fn mr_install(
    app: AppHandle,
    instance: String,
    project: String,
    kind: String,
    world: Option<String>,
) -> CmdResult<Vec<String>> {
    let root = root(&app)?;
    let inst = instances::get(&root, &instance).map_err(err)?;
    if project.starts_with(curseforge::PREFIX) {
        curseforge::install(&app, &root, &inst, &project, &kind, world.as_deref()).await
    } else {
        modrinth::install(&app, &root, &inst, &project, &kind, world.as_deref()).await
    }
    .map_err(err)
}

#[derive(Serialize)]
struct ModpackResult {
    instance: Instance,
    /// Archivos que el autor no deja descargar automáticamente (solo CurseForge).
    manual: Vec<curseforge::ManualFile>,
}

#[tauri::command]
async fn mr_modpack_versions(project: String) -> CmdResult<Vec<modrinth::PackVersion>> {
    if project.starts_with(curseforge::PREFIX) {
        curseforge::modpack_versions(&project).await
    } else {
        modrinth::modpack_versions(&project).await
    }
    .map_err(err)
}

#[tauri::command]
async fn mr_install_modpack(app: AppHandle, project: String, version: Option<String>) -> CmdResult<ModpackResult> {
    let root = root(&app)?;
    if project.starts_with(curseforge::PREFIX) {
        let (instance, manual) = curseforge::install_modpack(&app, &root, &project, version.as_deref()).await.map_err(err)?;
        Ok(ModpackResult { instance, manual })
    } else {
        let instance = modrinth::install_modpack(&app, &root, &project, version.as_deref()).await.map_err(err)?;
        Ok(ModpackResult { instance, manual: vec![] })
    }
}

#[tauri::command]
async fn import_modpack(app: AppHandle, path: String) -> CmdResult<ModpackResult> {
    let root = root(&app)?;
    let (instance, manual) = modpack::import(&app, &root, std::path::Path::new(&path)).await.map_err(err)?;
    Ok(ModpackResult { instance, manual })
}

#[tauri::command]
async fn export_modpack(app: AppHandle, instance: String, format: String, path: String) -> CmdResult<()> {
    if format != "modrinth" && format != "curseforge" {
        return Err("Formato desconocido".into());
    }
    let root = root(&app)?;
    modpack::export(&app, &root, &instance, &format, std::path::Path::new(&path)).await.map_err(err)
}

#[tauri::command]
fn list_content(app: AppHandle, instance: String, kind: String) -> CmdResult<Vec<modrinth::ContentItem>> {
    modrinth::list_content(&root(&app)?, &instance, &kind).map_err(err)
}

#[tauri::command]
fn toggle_content(app: AppHandle, instance: String, kind: String, file: String, enabled: bool) -> CmdResult<()> {
    modrinth::toggle_content(&root(&app)?, &instance, &kind, &file, enabled).map_err(err)
}

#[tauri::command]
fn delete_content(app: AppHandle, instance: String, kind: String, file: String) -> CmdResult<()> {
    modrinth::delete_content(&root(&app)?, &instance, &kind, &file).map_err(err)
}

#[tauri::command]
fn list_worlds(app: AppHandle, instance: String) -> CmdResult<Vec<String>> {
    modrinth::list_worlds(&root(&app)?, &instance).map_err(err)
}

#[cfg_attr(mobile, tauri::mobile_entry_point)]
pub fn run() {
    tauri::Builder::default()
        .plugin(tauri_plugin_opener::init())
        .plugin(tauri_plugin_dialog::init())
        .plugin(tauri_plugin_process::init())
        .plugin(tauri_plugin_updater::Builder::new().build())
        .manage(Arc::new(Runner::default()))
        .manage(Arc::new(AuthState::default()))
        // Al cerrar el launcher se cierra también la ventana de NameMC.
        .on_window_event(|window, event| {
            if window.label() == "main" && matches!(event, tauri::WindowEvent::Destroyed) {
                if let Some(w) = window.app_handle().get_webview_window("namemc") {
                    let _ = w.close();
                }
            }
        })
        .invoke_handler(tauri::generate_handler![
            app_info,
            get_versions,
            loader_versions,
            list_instances,
            create_instance,
            delete_instance,
            open_instance_folder,
            game_textures,
            read_image_file,
            set_instance_icon,
            set_instance_java,
            get_settings,
            save_settings,
            set_language,
            running_instances,
            stop_instance,
            launch_instance,
            get_account,
            login_start,
            login_cancel,
            logout,
            skin_profile,
            skin_read_file,
            skin_upload,
            skin_use_library,
            skin_reset,
            namemc_open,
            capes_catalog,
            capes_frames,
            capes_current,
            capes_set,
            wings_catalog,
            wings_current,
            wings_set,
            pets_catalog,
            pets_model,
            pets_current,
            pets_set,
            hats_catalog,
            world,
            hats_model,
            hats_current,
            hats_set,
            partners_list,
            partners_claims,
            partners_claim,
            capes_versions,
            tiquiclient_versions,
            namemc_preview,
            namemc_apply,
            cape_set,
            skin_library,
            skin_library_delete,
            mr_search,
            mr_install,
            mr_modpack_versions,
            mr_install_modpack,
            import_modpack,
            export_modpack,
            list_content,
            toggle_content,
            delete_content,
            list_worlds,
        ])
        .run(tauri::generate_context!())
        .expect("error al iniciar TiquiLauncher");
}
