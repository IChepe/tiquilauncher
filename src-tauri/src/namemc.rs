//! Integración con NameMC (namemc.com).
//!
//! Los términos de NameMC prohíben robots y scrapers, así que el launcher NUNCA recorre ni copia
//! su sitio. Lo que hace:
//! - Una ventana aparte que muestra NameMC tal cual, para que la persona navegue como en
//!   cualquier navegador. Esa ventana NO tiene acceso a los comandos del launcher (no está en
//!   ninguna capability): el botón "Usar esta skin" que se le inyecta solo navega a una URL
//!   especial que el launcher intercepta y cancela.
//! - Cuando la persona elige una skin (botón o enlace pegado), se descarga solo esa imagen.
//!   Para perfiles de jugadores se usa la API oficial de Mojang, no NameMC.

use anyhow::{anyhow, bail, Context, Result};
use base64::Engine;
use serde::Serialize;
use serde_json::Value;
use tauri::{AppHandle, Emitter, Manager, Url, WebviewUrl, WebviewWindowBuilder};
use tauri_plugin_opener::OpenerExt;

use crate::download::http;
use crate::skins::validate_png;

const SITE: &str = "https://namemc.com/minecraft-skins";
const WINDOW: &str = "namemc";
/// Host inventado (.invalid nunca existe) que usa el botón inyectado para hablar con el launcher.
const BRIDGE_HOST: &str = "tiquilauncher.invalid";

/// Qué eligió la persona: una skin de NameMC (por su hash) o la skin actual de un jugador.
#[derive(Debug, PartialEq)]
pub enum Pick {
    Skin(String),
    Player(String),
}

impl Pick {
    /// Forma corta para pasarla a la interfaz y de vuelta: "skin:<hash>" o "player:<nombre>".
    pub fn to_ref(&self) -> String {
        match self {
            Pick::Skin(h) => format!("skin:{h}"),
            Pick::Player(p) => format!("player:{p}"),
        }
    }

    pub fn from_ref(r: &str) -> Result<Pick> {
        let pick = match r.split_once(':') {
            Some(("skin", h)) if is_hash(h) => Pick::Skin(h.to_string()),
            Some(("player", p)) if is_player(p) => Pick::Player(p.to_string()),
            _ => bail!(crate::i18n::t("Skin inválida", "Invalid skin")),
        };
        Ok(pick)
    }
}

/// Hash de skin de NameMC: 16 caracteres hexadecimales.
fn is_hash(s: &str) -> bool {
    s.len() == 16 && s.bytes().all(|c| c.is_ascii_hexdigit())
}

/// Nombre de Minecraft (3–16, letras, números y _) o UUID (con o sin guiones).
fn is_player(s: &str) -> bool {
    let name = (1..=16).contains(&s.len()) && s.bytes().all(|c| c.is_ascii_alphanumeric() || c == b'_');
    let plain = s.replace('-', "");
    let uuid = plain.len() == 32 && plain.bytes().all(|c| c.is_ascii_hexdigit()) && (s.len() == 32 || s.len() == 36);
    name || uuid
}

fn is_namemc_host(host: &str) -> bool {
    host == "namemc.com" || host.ends_with(".namemc.com")
}

/// Saca la elección de la ruta de una página de NameMC: /skin/<hash> o /profile/<nombre>[.n].
fn pick_from_path(path: &str) -> Option<Pick> {
    let mut parts = path.trim_start_matches('/').split('/');
    match (parts.next(), parts.next()) {
        (Some("skin"), Some(h)) => {
            let h = h.to_ascii_lowercase();
            is_hash(&h).then_some(Pick::Skin(h))
        }
        (Some("profile"), Some(p)) => {
            // NameMC numera los nombres repetidos: "Steve.3" → "Steve".
            let p = p.split('.').next().unwrap_or("");
            let p = p.to_ascii_lowercase();
            is_player(&p).then_some(Pick::Player(p))
        }
        _ => None,
    }
}

/// Acepta un enlace de NameMC (skin o perfil) o un nombre de jugador.
pub fn parse_link(input: &str) -> Result<Pick> {
    let input = input.trim();
    if input.is_empty() {
        bail!(crate::i18n::t("Pega el enlace de una skin de NameMC", "Paste a NameMC skin link"));
    }
    if input.contains('/') {
        let with_scheme = if input.contains("://") { input.to_string() } else { format!("https://{input}") };
        let url = Url::parse(&with_scheme).map_err(|_| anyhow!(crate::i18n::t("Ese enlace no es válido", "That link isn't valid")))?;
        if !url.host_str().is_some_and(is_namemc_host) {
            bail!(crate::i18n::t("El enlace tiene que ser de namemc.com", "The link has to be from namemc.com"));
        }
        return pick_from_path(url.path())
            .ok_or_else(|| anyhow!(crate::i18n::t("Ese enlace no es de una skin ni de un jugador (ábrela en NameMC y copia su dirección)", "That link isn't a skin or a player (open it on NameMC and copy its address)")));
    }
    if is_player(input) {
        return Ok(Pick::Player(input.to_ascii_lowercase()));
    }
    bail!(crate::i18n::t("Pega el enlace de una skin de NameMC o el nombre de un jugador", "Paste a NameMC skin link or a player name"))
}

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
pub struct NamemcSkin {
    /// Referencia para aplicar después ("skin:<hash>" o "player:<nombre>").
    pub reference: String,
    pub data_url: String,
    /// Modelo conocido (solo para jugadores: Mojang lo dice). Si es None, la interfaz lo adivina.
    pub variant: Option<String>,
    pub label: String,
}

async fn get_bytes(url: &str) -> Result<Vec<u8>> {
    let res = http().get(url).send().await?;
    if res.status() == reqwest::StatusCode::NOT_FOUND {
        bail!(crate::i18n::t("No se encontró esa skin", "That skin wasn't found"));
    }
    if !res.status().is_success() {
        bail!(tr!("El servidor respondió con un error ({})", "The server answered with an error ({})", res.status()));
    }
    let bytes = res.bytes().await?;
    if bytes.len() > 64 * 1024 {
        bail!(crate::i18n::t("La skin descargada pesa demasiado", "The downloaded skin is too large"));
    }
    validate_png(&bytes)?;
    Ok(bytes.to_vec())
}

/// Skin actual de un jugador con la API oficial de Mojang. Devuelve (png, modelo, nombre).
async fn player_skin(player: &str) -> Result<(Vec<u8>, String, String)> {
    let id = if player.len() >= 32 {
        player.replace('-', "")
    } else {
        let res = http().get(format!("https://api.mojang.com/users/profiles/minecraft/{player}")).send().await?;
        if res.status() == reqwest::StatusCode::NOT_FOUND || res.status() == reqwest::StatusCode::NO_CONTENT {
            bail!(tr!("No existe ningún jugador llamado \"{player}\"", "There's no player called \"{player}\""));
        }
        let v: Value = res.error_for_status()?.json().await?;
        v["id"].as_str().context(crate::i18n::t("Respuesta inesperada de Mojang", "Unexpected response from Mojang"))?.to_string()
    };
    let res = http().get(format!("https://sessionserver.mojang.com/session/minecraft/profile/{id}")).send().await?;
    if !res.status().is_success() {
        bail!(crate::i18n::t("No se encontró ese jugador", "That player wasn't found"));
    }
    let profile: Value = res.json().await?;
    let name = profile["name"].as_str().unwrap_or(player).to_string();
    let encoded = profile["properties"]
        .as_array()
        .and_then(|a| a.iter().find(|p| p["name"] == "textures"))
        .and_then(|p| p["value"].as_str())
        .context(crate::i18n::t("Ese jugador no tiene skin", "That player has no skin"))?;
    let textures: Value = serde_json::from_slice(&base64::engine::general_purpose::STANDARD.decode(encoded)?)?;
    let skin = &textures["textures"]["SKIN"];
    let url = skin["url"].as_str().context(crate::i18n::t("Ese jugador usa la skin por defecto", "That player uses the default skin"))?;
    let url = url.replace("http://", "https://");
    if !url.starts_with("https://textures.minecraft.net/") {
        bail!(crate::i18n::t("Textura con dirección inesperada", "Texture with an unexpected address"));
    }
    let variant = if skin["metadata"]["model"] == "slim" { "slim" } else { "classic" };
    Ok((get_bytes(&url).await?, variant.to_string(), name))
}

/// Descarga la skin elegida. Devuelve (png, modelo si se conoce, nombre para mostrar).
pub async fn download(pick: &Pick) -> Result<(Vec<u8>, Option<String>, String)> {
    match pick {
        Pick::Skin(h) => {
            let bytes = get_bytes(&format!("https://s.namemc.com/i/{h}.png")).await?;
            Ok((bytes, None, crate::i18n::t("Skin de NameMC", "NameMC skin").into()))
        }
        Pick::Player(p) => {
            let (bytes, variant, name) = player_skin(p).await?;
            Ok((bytes, Some(variant), tr!("Skin de {name}", "{name}'s skin")))
        }
    }
}

pub async fn preview(pick: Pick) -> Result<NamemcSkin> {
    let (bytes, variant, label) = download(&pick).await?;
    Ok(NamemcSkin {
        reference: pick.to_ref(),
        data_url: crate::skins::data_url(&bytes),
        variant,
        label,
    })
}

/// Script que se inyecta en NameMC: muestra un botón flotante en páginas de skins y de perfiles.
/// No tiene acceso a nada del launcher; solo cambia de página a la URL puente.
const INJECT: &str = r#"
(function () {
  if (window.top !== window) return;
  var RE = /^\/(skin\/[0-9a-f]{16}|profile\/[^\/?#]+)/i;
  var btn = null;
  function tick() {
    if (!document.body) return;
    var m = location.pathname.match(RE);
    if (!btn) {
      btn = document.createElement("button");
      btn.type = "button";
      btn.setAttribute("style", [
        "position:fixed", "right:20px", "bottom:20px", "z-index:2147483647",
        "padding:12px 18px", "border:none", "border-radius:12px", "cursor:pointer",
        "font:600 14px/1 system-ui,Segoe UI,sans-serif", "color:#06140d",
        "background:#3ddc84", "box-shadow:0 8px 24px rgba(0,0,0,.35)"
      ].join(";"));
      btn.addEventListener("click", function () {
        var m2 = location.pathname.match(RE);
        if (m2) location.href = "https://BRIDGE/usar/" + m2[1];
      });
      document.body.appendChild(btn);
    }
    btn.style.display = m ? "block" : "none";
    if (m) btn.textContent = /^skin\//i.test(m[1])
      ? "⬇  Usar esta skin en TiquiLauncher"
      : "⬇  Usar la skin de este jugador";
  }
  setInterval(tick, 400);
})();
"#;

/// Abre (o enfoca) la ventana de NameMC.
pub fn open_window(app: &AppHandle) -> Result<()> {
    if let Some(w) = app.get_webview_window(WINDOW) {
        let _ = w.unminimize();
        w.set_focus()?;
        return Ok(());
    }
    let handle = app.clone();
    let script = INJECT.replace("BRIDGE", BRIDGE_HOST);
    WebviewWindowBuilder::new(app, WINDOW, WebviewUrl::External(SITE.parse()?))
        .title("NameMC — TiquiLauncher")
        .inner_size(1180.0, 800.0)
        .min_inner_size(700.0, 500.0)
        .center()
        .initialization_script(&script)
        .on_navigation(move |url: &Url| {
            let host = url.host_str().unwrap_or("");
            if host == BRIDGE_HOST {
                if let Some(pick) = url.path().strip_prefix("/usar").and_then(pick_from_path) {
                    let _ = handle.emit_to("main", "namemc-pick", pick.to_ref());
                    if let Some(main) = handle.get_webview_window("main") {
                        let _ = main.unminimize();
                        let _ = main.set_focus();
                    }
                }
                return false;
            }
            let https = url.scheme() == "https";
            // Dentro de la ventana solo NameMC (y la verificación anti-bots de Cloudflare).
            if https && (is_namemc_host(host) || host == "challenges.cloudflare.com") {
                return true;
            }
            if url.scheme() == "about" {
                return true;
            }
            // Cualquier otro enlace se abre en el navegador normal de la persona.
            if https || url.scheme() == "http" {
                let _ = handle.opener().open_url(url.as_str(), None::<&str>);
            }
            false
        })
        .build()?;
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn links() {
        let h = "12b92a9206470fe2";
        assert_eq!(parse_link(&format!("https://namemc.com/skin/{h}")).unwrap(), Pick::Skin(h.into()));
        assert_eq!(parse_link(&format!("es.namemc.com/skin/{}?x=1", h.to_uppercase())).unwrap(), Pick::Skin(h.into()));
        assert_eq!(parse_link("https://namemc.com/profile/Notch.1").unwrap(), Pick::Player("notch".into()));
        assert_eq!(parse_link("https://es.namemc.com/profile/Dream").unwrap(), Pick::Player("dream".into()));
        assert_eq!(
            parse_link("https://namemc.com/profile/069a79f4-44e9-4726-a5be-fca90e38aaf5").unwrap(),
            Pick::Player("069a79f4-44e9-4726-a5be-fca90e38aaf5".into())
        );
        assert_eq!(parse_link("Notch").unwrap(), Pick::Player("notch".into()));
        assert!(parse_link(&format!("https://evil.com/skin/{h}")).is_err());
        assert!(parse_link(&format!("https://namemc.com.evil.com/skin/{h}")).is_err());
        assert!(parse_link("https://namemc.com/minecraft-skins").is_err());
        assert!(parse_link("https://namemc.com/skin/123").is_err());
        assert!(parse_link("nombre con espacios").is_err());
        assert!(parse_link("../../etc").is_err());
        assert_eq!(Pick::from_ref(&Pick::Skin(h.into()).to_ref()).unwrap(), Pick::Skin(h.into()));
        assert!(Pick::from_ref("player:a/b").is_err());
        assert!(Pick::from_ref("skin:zz").is_err());
        assert_eq!(pick_from_path(&format!("/usar/skin/{h}").replace("/usar", "")), Some(Pick::Skin(h.into())));
    }
}
