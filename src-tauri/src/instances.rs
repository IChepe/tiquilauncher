//! Instancias (cada una con su propia carpeta de juego) y ajustes del launcher.

use anyhow::{Context, Result, bail};
use serde::{Deserialize, Serialize};
use std::path::{Path, PathBuf};
use std::time::{SystemTime, UNIX_EPOCH};

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct Instance {
    pub id: String,
    pub name: String,
    pub version: String,
    #[serde(default = "vanilla")]
    pub loader: String,
    pub created: u64,
    #[serde(default)]
    pub last_played: Option<u64>,
    #[serde(default)]
    pub accent: u32,
    /// Versión del cargador de mods (Fabric/Quilt).
    #[serde(default)]
    pub loader_version: Option<String>,
    /// Ícono (por ejemplo, el de un modpack de Modrinth).
    #[serde(default)]
    pub icon_url: Option<String>,
    /// Ícono elegido por el usuario (bloque, objeto, cabeza de mob o imagen propia), como PNG en data URL.
    #[serde(default)]
    pub icon_data: Option<String>,
    /// Cliente integrado: "tiquiclient" = Fabric con el mod TiquiClient y FPS Boost.
    #[serde(default)]
    pub client: Option<String>,
    /// Memoria, Java y argumentos solo para esta instancia; None = los ajustes generales.
    #[serde(default)]
    pub ram_mb: Option<u32>,
    #[serde(default)]
    pub java_path: Option<String>,
    #[serde(default)]
    pub java_args: Option<String>,
}

fn vanilla() -> String {
    "vanilla".into()
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase", default)]
pub struct Settings {
    pub ram_mb: u32,
    pub java_path: Option<String>,
    /// Argumentos extra de Java ("-XX:+UseZGC").
    pub java_args: String,
    pub show_snapshots: bool,
    /// bosque | carreta | tricolor | arenal
    pub theme: String,
    /// Animaciones de los banners (rana, lava, sol, bandera). Se pueden apagar.
    pub animations: bool,
    /// Instalar el mod TiquiCapes en instancias con mods para ver las capas de TiquiLauncher.
    pub capes: bool,
    /// Estilo del botón Jugar: tiqui | minecraft
    pub play_style: String,
    /// "es" | "en", o "" para usar el idioma del sistema.
    pub language: String,
}

impl Default for Settings {
    fn default() -> Self {
        Self {
            ram_mb: 4096,
            java_path: None,
            java_args: String::new(),
            show_snapshots: false,
            theme: "bosque".into(),
            animations: true,
            capes: true,
            play_style: "tiqui".into(),
            language: String::new(),
        }
    }
}

pub fn now() -> u64 {
    SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|d| d.as_millis() as u64)
        .unwrap_or(0)
}

fn instances_dir(root: &Path) -> PathBuf {
    root.join("instances")
}

/// Evita que un id manipulado salga de la carpeta de instancias.
fn check_id(id: &str) -> Result<()> {
    if id.is_empty() || !id.chars().all(|c| c.is_ascii_alphanumeric() || c == '-') {
        bail!(crate::i18n::t("Id de instancia inválido", "Invalid instance id"));
    }
    Ok(())
}

pub fn instance_dir(root: &Path, id: &str) -> Result<PathBuf> {
    check_id(id)?;
    Ok(instances_dir(root).join(id))
}

pub fn list(root: &Path) -> Result<Vec<Instance>> {
    let mut out = Vec::new();
    let Ok(entries) = std::fs::read_dir(instances_dir(root)) else {
        return Ok(out);
    };
    for entry in entries.flatten() {
        let file = entry.path().join("instance.json");
        if let Ok(bytes) = std::fs::read(&file) {
            if let Ok(inst) = serde_json::from_slice::<Instance>(&bytes) {
                out.push(inst);
            }
        }
    }
    out.sort_by_key(|i| std::cmp::Reverse(i.last_played.unwrap_or(i.created)));
    Ok(out)
}

pub fn get(root: &Path, id: &str) -> Result<Instance> {
    let file = instance_dir(root, id)?.join("instance.json");
    let bytes = std::fs::read(&file).context(crate::i18n::t("La instancia no existe", "The instance doesn't exist"))?;
    Ok(serde_json::from_slice(&bytes)?)
}

pub fn save(root: &Path, inst: &Instance) -> Result<()> {
    let dir = instance_dir(root, &inst.id)?;
    std::fs::create_dir_all(&dir)?;
    std::fs::write(dir.join("instance.json"), serde_json::to_vec_pretty(inst)?)?;
    Ok(())
}

pub fn create(
    root: &Path,
    name: &str,
    version: &str,
    loader: &str,
    loader_version: Option<String>,
    icon_url: Option<String>,
) -> Result<Instance> {
    let name = name.trim();
    if name.is_empty() || name.chars().count() > 40 {
        bail!(crate::i18n::t("El nombre debe tener entre 1 y 40 caracteres", "The name must be between 1 and 40 characters"));
    }
    let slug: String = name
        .to_lowercase()
        .chars()
        .map(|c| if c.is_ascii_alphanumeric() { c } else { '-' })
        .collect::<String>()
        .split('-')
        .filter(|s| !s.is_empty())
        .collect::<Vec<_>>()
        .join("-");
    let created = now();
    let id = format!("{}-{:x}", if slug.is_empty() { "instancia" } else { &slug }, created);
    let inst = Instance {
        id,
        name: name.to_string(),
        version: version.to_string(),
        loader: loader.to_string(),
        created,
        last_played: None,
        accent: (created % 4) as u32,
        loader_version,
        icon_url,
        icon_data: None,
        client: None,
        ram_mb: None,
        java_path: None,
        java_args: None,
    };
    save(root, &inst)?;
    Ok(inst)
}

pub fn delete(root: &Path, id: &str) -> Result<()> {
    let dir = instance_dir(root, id)?;
    if dir.exists() {
        std::fs::remove_dir_all(&dir)?;
    }
    Ok(())
}

fn check_java(ram_mb: u32, path: Option<&str>, args: &str) -> Result<()> {
    if !(1024..=65536).contains(&ram_mb) {
        bail!(crate::i18n::t("La RAM debe estar entre 1 y 64 GB", "RAM must be between 1 and 64 GB"));
    }
    if let Some(p) = path.map(str::trim).filter(|p| !p.is_empty()) {
        crate::java::check_path(p)?;
    }
    crate::java::check_args(args)
}

/// Guarda la memoria y el Java de una instancia (None = usar los ajustes generales).
pub fn set_java(root: &Path, id: &str, ram_mb: Option<u32>, java_path: Option<String>, java_args: Option<String>) -> Result<Instance> {
    check_java(ram_mb.unwrap_or(4096), java_path.as_deref(), java_args.as_deref().unwrap_or(""))?;
    let mut inst = get(root, id)?;
    inst.ram_mb = ram_mb;
    inst.java_path = java_path.map(|p| p.trim().to_string()).filter(|p| !p.is_empty());
    inst.java_args = java_args.map(|a| a.trim().to_string());
    save(root, &inst)?;
    Ok(inst)
}

/// Ajustes con los que se abre una instancia: los suyos y, donde no tenga, los generales.
pub fn effective(inst: &Instance, general: &Settings) -> Settings {
    let mut s = general.clone();
    if let Some(r) = inst.ram_mb {
        s.ram_mb = r;
    }
    if inst.java_path.is_some() {
        s.java_path = inst.java_path.clone();
    }
    if let Some(a) = &inst.java_args {
        s.java_args = a.clone();
    }
    s
}

/// Antes no había dónde poner argumentos y algunos los escribieron en la ruta de Java: se pasan a su lugar.
fn move_misplaced_args(mut s: Settings) -> Settings {
    if s.java_args.is_empty() && s.java_path.as_deref().is_some_and(|p| p.trim_start().starts_with('-')) {
        s.java_args = s.java_path.take().unwrap_or_default().trim().to_string();
    }
    s
}

pub fn load_settings(root: &Path) -> Settings {
    let s = std::fs::read(root.join("settings.json")).ok().and_then(|b| serde_json::from_slice(&b).ok()).unwrap_or_default();
    move_misplaced_args(s)
}

/// Los 4 temas ticos y uno por país (src/lib/paises.ts).
const THEMES: [&str; 25] = [
    "bosque", "carreta", "tricolor", "arenal",
    "argentina", "bolivia", "brasil", "chile", "colombia", "costarica", "cuba",
    "ecuador", "elsalvador", "guatemala", "haiti", "honduras", "mexico", "nicaragua",
    "panama", "paraguay", "peru", "puertorico", "dominicana", "uruguay", "venezuela",
];

pub fn save_settings(root: &Path, s: &Settings) -> Result<()> {
    if !THEMES.contains(&s.theme.as_str()) {
        bail!(crate::i18n::t("Tema desconocido", "Unknown theme"));
    }
    let old = load_settings(root);
    // Lo que ya estaba guardado no se vuelve a revisar: no debe estorbar para cambiar otra cosa, como el tema.
    check_java(s.ram_mb, s.java_path.as_deref().filter(|_| s.java_path != old.java_path), &s.java_args)?;
    std::fs::create_dir_all(root)?;
    std::fs::write(root.join("settings.json"), serde_json::to_vec_pretty(s)?)?;
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn ajustes_por_instancia() {
        // Una instancia y unos ajustes guardados por una versión anterior, sin los campos nuevos.
        let vieja: Instance = serde_json::from_str(r#"{"id":"a","name":"A","version":"1.20.1","created":1}"#).unwrap();
        let general: Settings = serde_json::from_str(r#"{"ramMb":6144,"javaPath":null}"#).unwrap();
        let s = effective(&vieja, &general);
        assert_eq!((s.ram_mb, s.java_path, s.java_args.as_str()), (6144, None, ""));

        let dir = std::env::temp_dir().join(format!("tiqui-inst-{}", std::process::id()));
        save(&dir, &vieja).unwrap();
        set_java(&dir, "a", Some(8192), None, Some(" -XX:+UseZGC ".into())).unwrap();
        let general = Settings { java_args: "-Dgeneral=1".into(), ..general };
        let s = effective(&get(&dir, "a").unwrap(), &general);
        assert_eq!((s.ram_mb, s.java_args.as_str()), (8192, "-XX:+UseZGC"));
        // Vacío a propósito: no hereda los generales. None: sí.
        set_java(&dir, "a", None, None, Some(String::new())).unwrap();
        assert_eq!(effective(&get(&dir, "a").unwrap(), &general).java_args, "");
        set_java(&dir, "a", None, None, None).unwrap();
        assert_eq!(effective(&get(&dir, "a").unwrap(), &general).java_args, "-Dgeneral=1");
        assert!(set_java(&dir, "a", Some(100), None, None).is_err() && set_java(&dir, "a", None, None, Some("hola".into())).is_err());
        let _ = std::fs::remove_dir_all(dir);

        let s = move_misplaced_args(serde_json::from_str(r#"{"javaPath":"-Xmx5G -XX:+UseZGC"}"#).unwrap());
        assert_eq!((s.java_path, s.java_args.as_str()), (None, "-Xmx5G -XX:+UseZGC"));
        let s = move_misplaced_args(serde_json::from_str(r#"{"javaPath":"C:/java/javaw.exe"}"#).unwrap());
        assert_eq!(s.java_path.as_deref(), Some("C:/java/javaw.exe"));
    }
}
