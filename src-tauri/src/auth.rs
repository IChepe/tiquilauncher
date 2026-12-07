//! Inicio de sesión con Microsoft (lo que hace "premium" al launcher).
//!
//! Cadena: Microsoft (código de dispositivo) → Xbox Live → XSTS → Minecraft
//! → perfil (si la cuenta no tiene el juego, no hay perfil y no se puede jugar).
//!
//! Solo el refresh token de Microsoft se guarda, y va al almacén seguro del
//! sistema (Administrador de credenciales en Windows). Nunca se guardan contraseñas.

use crate::download::http;
use anyhow::{Context, Result, anyhow, bail};
use serde::{Deserialize, Serialize};
use serde_json::{Value, json};
use std::path::{Path, PathBuf};
use std::sync::Mutex;
use std::sync::atomic::{AtomicU64, Ordering};
use std::time::{Duration, Instant};
use tauri::{AppHandle, Emitter};

/// Client ID de la app registrada en Azure. Es un identificador público (no es secreto).
/// Se puede reemplazar al compilar con la variable de entorno TIQUI_MS_CLIENT_ID.
const DEFAULT_CLIENT_ID: &str = "af9d6c0a-7e67-49df-bdd6-89f935578de7";

const SCOPE: &str = "XboxLive.signin offline_access";
const DEVICE_URL: &str = "https://login.microsoftonline.com/consumers/oauth2/v2.0/devicecode";
const TOKEN_URL: &str = "https://login.microsoftonline.com/consumers/oauth2/v2.0/token";
const MC_API: &str = "https://api.minecraftservices.com";
const KEYRING_SERVICE: &str = "TiquiLauncher";

pub fn not_owned() -> &'static str {
    crate::i18n::t("Esta cuenta no tiene Minecraft: Java Edition. TiquiLauncher es solo para cuentas con el juego comprado.", "This account doesn't own Minecraft: Java Edition. TiquiLauncher only works with accounts that bought the game.")
}

pub fn client_id() -> String {
    option_env!("TIQUI_MS_CLIENT_ID")
        .filter(|s| !s.trim().is_empty())
        .unwrap_or(DEFAULT_CLIENT_ID)
        .to_string()
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct Account {
    pub uuid: String,
    pub name: String,
}

#[derive(Clone)]
pub struct McSession {
    pub token: String,
    pub account: Account,
    expires: Instant,
}

#[derive(Default)]
pub struct AuthState {
    session: Mutex<Option<McSession>>,
    /// Cada inicio de sesión nuevo incrementa esto; un sondeo viejo ve el cambio y se detiene.
    generation: AtomicU64,
}

#[derive(Clone, Serialize)]
#[serde(rename_all = "camelCase")]
pub struct DeviceCode {
    pub user_code: String,
    pub verification_uri: String,
    pub expires_in: u64,
}

#[derive(Clone, Serialize)]
struct AuthEvent {
    /// waiting | xbox | minecraft | done | error
    state: &'static str,
    message: Option<String>,
    account: Option<Account>,
}

fn emit(app: &AppHandle, state: &'static str, message: Option<String>, account: Option<Account>) {
    let _ = app.emit("auth-status", AuthEvent { state, message, account });
}

// ---------- Almacén seguro (en trozos: Windows limita el tamaño de cada credencial) ----------

fn entry(user: &str) -> Result<keyring::Entry> {
    Ok(keyring::Entry::new(KEYRING_SERVICE, user)?)
}

fn store_refresh(token: &str) -> Result<()> {
    clear_refresh();
    let chunks: Vec<&[u8]> = token.as_bytes().chunks(1000).collect();
    for (i, c) in chunks.iter().enumerate() {
        entry(&format!("refresh.{i}"))?.set_password(std::str::from_utf8(c)?)?;
    }
    entry("refresh.count")?.set_password(&chunks.len().to_string())?;
    Ok(())
}

fn load_refresh() -> Result<String> {
    let n: usize = entry("refresh.count")?
        .get_password()
        .context(crate::i18n::t("No hay una sesión guardada", "There's no saved session"))?
        .parse()?;
    let mut out = String::new();
    for i in 0..n {
        out.push_str(&entry(&format!("refresh.{i}"))?.get_password()?);
    }
    Ok(out)
}

fn clear_refresh() {
    let n = entry("refresh.count")
        .and_then(|e| Ok(e.get_password()?))
        .ok()
        .and_then(|s| s.parse::<usize>().ok())
        .unwrap_or(0);
    for i in 0..n {
        if let Ok(e) = entry(&format!("refresh.{i}")) {
            let _ = e.delete_credential();
        }
    }
    if let Ok(e) = entry("refresh.count") {
        let _ = e.delete_credential();
    }
}

// ---------- Cuenta guardada (solo nombre y UUID, nada secreto) ----------

fn account_file(root: &Path) -> PathBuf {
    root.join("account.json")
}

pub fn saved_account(root: &Path) -> Option<Account> {
    std::fs::read(account_file(root))
        .ok()
        .and_then(|b| serde_json::from_slice(&b).ok())
}

fn save_account(root: &Path, acc: &Account) -> Result<()> {
    std::fs::create_dir_all(root)?;
    std::fs::write(account_file(root), serde_json::to_vec_pretty(acc)?)?;
    Ok(())
}

// ---------- Cadena de tokens ----------

fn ms_error(v: &Value) -> String {
    v["error_description"]
        .as_str()
        .or(v["error"].as_str())
        .unwrap_or(crate::i18n::t("error desconocido", "unknown error"))
        .lines()
        .next()
        .unwrap_or("")
        .to_string()
}

/// Microsoft → Xbox Live → XSTS → token de Minecraft (y segundos de validez).
async fn minecraft_token(app: Option<&AppHandle>, ms_access: &str) -> Result<(String, u64)> {
    if let Some(app) = app {
        emit(app, "xbox", None, None);
    }
    let xbl: Value = http()
        .post("https://user.auth.xboxlive.com/user/authenticate")
        .header("Accept", "application/json")
        .json(&json!({
            "Properties": {
                "AuthMethod": "RPS",
                "SiteName": "user.auth.xboxlive.com",
                "RpsTicket": format!("d={ms_access}")
            },
            "RelyingParty": "http://auth.xboxlive.com",
            "TokenType": "JWT"
        }))
        .send()
        .await?
        .error_for_status()
        .context(crate::i18n::t("Xbox Live rechazó el inicio de sesión", "Xbox Live rejected the sign-in"))?
        .json()
        .await?;
    let xbl_token = xbl["Token"].as_str().ok_or_else(|| anyhow!(crate::i18n::t("Respuesta de Xbox inválida", "Invalid response from Xbox")))?;
    let uhs = xbl["DisplayClaims"]["xui"][0]["uhs"]
        .as_str()
        .ok_or_else(|| anyhow!(crate::i18n::t("Respuesta de Xbox inválida", "Invalid response from Xbox")))?
        .to_string();

    let res = http()
        .post("https://xsts.auth.xboxlive.com/xsts/authorize")
        .header("Accept", "application/json")
        .json(&json!({
            "Properties": { "SandboxId": "RETAIL", "UserTokens": [xbl_token] },
            "RelyingParty": "rp://api.minecraftservices.com/",
            "TokenType": "JWT"
        }))
        .send()
        .await?;
    if res.status().as_u16() == 401 {
        let v: Value = res.json().await.unwrap_or_default();
        match v["XErr"].as_u64() {
            Some(2148916233) => bail!(crate::i18n::t("Esta cuenta de Microsoft no tiene perfil de Xbox. Entra una vez a xbox.com para crearlo y vuelve a intentar.", "This Microsoft account has no Xbox profile. Sign in once at xbox.com to create it and try again.")),
            Some(2148916235) => bail!(crate::i18n::t("Xbox Live no está disponible en el país de esta cuenta.", "Xbox Live isn't available in this account's country.")),
            Some(2148916236) | Some(2148916237) => {
                bail!(crate::i18n::t("La cuenta necesita verificación de edad. Complétala en xbox.com.", "The account needs age verification. Complete it at xbox.com."))
            }
            Some(2148916238) => bail!(crate::i18n::t("Es una cuenta de menor de edad: un adulto debe agregarla a un grupo familiar de Microsoft.", "This is a child account: an adult must add it to a Microsoft family group.")),
            _ => bail!(crate::i18n::t("Xbox rechazó la cuenta (XSTS).", "Xbox rejected the account (XSTS).")),
        }
    }
    let xsts: Value = res.error_for_status()?.json().await?;
    let xsts_token = xsts["Token"].as_str().ok_or_else(|| anyhow!(crate::i18n::t("Respuesta XSTS inválida", "Invalid XSTS response")))?;

    if let Some(app) = app {
        emit(app, "minecraft", None, None);
    }
    let res = http()
        .post(format!("{MC_API}/authentication/login_with_xbox"))
        .json(&json!({ "identityToken": format!("XBL3.0 x={uhs};{xsts_token}") }))
        .send()
        .await?;
    if res.status().as_u16() == 403 {
        // La respuesta de error no trae tokens: solo el motivo del rechazo.
        let body = res.text().await.unwrap_or_default();
        eprintln!("[login] Minecraft respondió 403: {body}");
        if body.contains("Invalid app registration") {
            bail!(crate::i18n::t("Mojang todavía no aprobó esta app para usar la API de Minecraft. Revisa la guía docs/AZURE.md (paso \"Pedir acceso a Mojang\").", "Mojang hasn't approved this app for the Minecraft API yet. See the docs/AZURE.md guide (step \"Pedir acceso a Mojang\")."));
        }
        let reason = serde_json::from_str::<Value>(&body)
            .ok()
            .and_then(|v| v["errorMessage"].as_str().or(v["error"].as_str()).map(String::from))
            .unwrap_or_else(|| crate::i18n::t("sin detalles", "no details").into());
        bail!(tr!("Minecraft rechazó el inicio de sesión (403): {reason}", "Minecraft rejected the sign-in (403): {reason}"));
    }
    let mc: Value = res
        .error_for_status()
        .context(crate::i18n::t("Minecraft rechazó el inicio de sesión", "Minecraft rejected the sign-in"))?
        .json()
        .await?;
    let token = mc["access_token"]
        .as_str()
        .ok_or_else(|| anyhow!(crate::i18n::t("Respuesta de Minecraft inválida", "Invalid response from Minecraft")))?
        .to_string();
    Ok((token, mc["expires_in"].as_u64().unwrap_or(3600)))
}

/// El perfil solo existe si la cuenta tiene el juego (compra o Game Pass).
pub async fn fetch_profile(token: &str) -> Result<Value> {
    let res = http()
        .get(format!("{MC_API}/minecraft/profile"))
        .bearer_auth(token)
        .send()
        .await?;
    if res.status().as_u16() == 404 {
        bail!(not_owned());
    }
    Ok(res.error_for_status()?.json().await?)
}

fn account_from_profile(p: &Value) -> Result<Account> {
    Ok(Account {
        uuid: p["id"].as_str().ok_or_else(|| anyhow!(crate::i18n::t("Perfil inválido", "Invalid profile")))?.to_string(),
        name: p["name"].as_str().ok_or_else(|| anyhow!(crate::i18n::t("Perfil inválido", "Invalid profile")))?.to_string(),
    })
}

async fn finish_login(
    app: Option<&AppHandle>,
    auth: &AuthState,
    root: &Path,
    ms_access: &str,
    refresh: Option<&str>,
) -> Result<McSession> {
    let (token, expires_in) = minecraft_token(app, ms_access).await?;
    let profile = fetch_profile(&token).await?;
    let account = account_from_profile(&profile)?;
    if let Some(r) = refresh {
        store_refresh(r).context(crate::i18n::t("No se pudo guardar la sesión en el almacén seguro", "Couldn't save the session in the secure store"))?;
    }
    save_account(root, &account)?;
    let session = McSession {
        token,
        account,
        expires: Instant::now() + Duration::from_secs(expires_in),
    };
    *auth.session.lock().unwrap() = Some(session.clone());
    Ok(session)
}

// ---------- API pública ----------

/// Inicia el flujo de "código de dispositivo": el usuario abre microsoft.com/link,
/// escribe el código y aprueba. Mientras tanto sondeamos en segundo plano.
pub async fn start(app: AppHandle, auth: std::sync::Arc<AuthState>, root: PathBuf) -> Result<DeviceCode> {
    let cid = client_id();
    let v: Value = http()
        .post(DEVICE_URL)
        .form(&[("client_id", cid.as_str()), ("scope", SCOPE)])
        .send()
        .await?
        .json()
        .await?;
    if v.get("error").is_some() {
        let desc = ms_error(&v);
        if desc.contains("AADSTS70002") {
            bail!(crate::i18n::t("La app de Azure no tiene activado \"Permitir flujos de cliente público\". Actívalo en Azure → tu app → Autenticación (ver docs/AZURE.md, paso 3).", "The Azure app doesn't have \"Allow public client flows\" enabled. Turn it on in Azure → your app → Authentication (see docs/AZURE.md, step 3)."));
        }
        if desc.contains("AADSTS700016") || desc.contains("AADSTS50020") {
            bail!(crate::i18n::t("La app de Azure no acepta cuentas personales de Microsoft. Debe permitir \"Cuentas de Microsoft personales\" (ver docs/AZURE.md, paso 2).", "The Azure app doesn't accept personal Microsoft accounts. It must allow \"Personal Microsoft accounts\" (see docs/AZURE.md, step 2)."));
        }
        bail!("Microsoft: {desc}");
    }
    let device_code = v["device_code"].as_str().ok_or_else(|| anyhow!(crate::i18n::t("Respuesta inválida", "Invalid response")))?.to_string();
    let code = DeviceCode {
        user_code: v["user_code"].as_str().unwrap_or_default().to_string(),
        verification_uri: v["verification_uri"]
            .as_str()
            .unwrap_or("https://www.microsoft.com/link")
            .to_string(),
        expires_in: v["expires_in"].as_u64().unwrap_or(900),
    };
    let mut interval = v["interval"].as_u64().unwrap_or(5).max(2);
    let generation = auth.generation.fetch_add(1, Ordering::SeqCst) + 1;
    let deadline = Instant::now() + Duration::from_secs(code.expires_in);

    tauri::async_runtime::spawn(async move {
        emit(&app, "waiting", None, None);
        loop {
            tokio::time::sleep(Duration::from_secs(interval)).await;
            if auth.generation.load(Ordering::SeqCst) != generation {
                return; // cancelado o reemplazado
            }
            if Instant::now() > deadline {
                emit(&app, "error", Some(crate::i18n::t("El código expiró. Inténtalo de nuevo.", "The code expired. Try again.").into()), None);
                return;
            }
            let res = http()
                .post(TOKEN_URL)
                .form(&[
                    ("grant_type", "urn:ietf:params:oauth:grant-type:device_code"),
                    ("client_id", cid.as_str()),
                    ("device_code", device_code.as_str()),
                ])
                .send()
                .await;
            let v: Value = match res {
                Ok(r) => r.json().await.unwrap_or_default(),
                Err(_) => continue, // fallo de red puntual: reintentar
            };
            match v["error"].as_str() {
                Some("authorization_pending") => continue,
                Some("slow_down") => {
                    interval += 5;
                    continue;
                }
                Some("authorization_declined") => {
                    emit(&app, "error", Some(crate::i18n::t("Cancelaste el inicio de sesión.", "You cancelled the sign-in.").into()), None);
                    return;
                }
                Some(_) => {
                    emit(&app, "error", Some(format!("Microsoft: {}", ms_error(&v))), None);
                    return;
                }
                None => {}
            }
            let access = v["access_token"].as_str().unwrap_or_default().to_string();
            let refresh = v["refresh_token"].as_str().map(String::from);
            match finish_login(Some(&app), &auth, &root, &access, refresh.as_deref()).await {
                Ok(s) => emit(&app, "done", None, Some(s.account)),
                Err(e) => emit(&app, "error", Some(format!("{e:#}")), None),
            }
            return;
        }
    });
    Ok(code)
}

pub fn cancel(auth: &AuthState) {
    auth.generation.fetch_add(1, Ordering::SeqCst);
}

/// Devuelve una sesión válida, renovándola en silencio si expiró.
pub async fn session(auth: &AuthState, root: &Path) -> Result<McSession> {
    if let Some(s) = auth.session.lock().unwrap().clone() {
        if s.expires > Instant::now() + Duration::from_secs(120) {
            return Ok(s);
        }
    }
    let refresh = load_refresh().context(crate::i18n::t("Inicia sesión con tu cuenta de Microsoft", "Sign in with your Microsoft account"))?;
    let cid = client_id();
    let v: Value = http()
        .post(TOKEN_URL)
        .form(&[
            ("client_id", cid.as_str()),
            ("grant_type", "refresh_token"),
            ("refresh_token", refresh.as_str()),
            ("scope", SCOPE),
        ])
        .send()
        .await?
        .json()
        .await?;
    if v.get("error").is_some() {
        bail!(crate::i18n::t("Tu sesión expiró. Vuelve a iniciar sesión con Microsoft.", "Your session expired. Sign in with Microsoft again."));
    }
    let access = v["access_token"].as_str().unwrap_or_default().to_string();
    let new_refresh = v["refresh_token"].as_str().map(String::from);
    finish_login(None, auth, root, &access, new_refresh.as_deref()).await
}

pub fn logout(auth: &AuthState, root: &Path) {
    cancel(auth);
    clear_refresh();
    *auth.session.lock().unwrap() = None;
    let _ = std::fs::remove_file(account_file(root));
}
