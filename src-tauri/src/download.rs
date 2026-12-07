//! Descargas en paralelo con verificación SHA1 y eventos de progreso para la interfaz.

use anyhow::{Context, Result, bail};
use futures::{StreamExt, stream};
use serde::Serialize;
use serde::de::DeserializeOwned;
use sha1::{Digest, Sha1};
use std::collections::HashSet;
use std::path::PathBuf;
use std::sync::OnceLock;
use std::sync::atomic::{AtomicU64, Ordering};
use std::time::Duration;
use tauri::{AppHandle, Emitter};

/// Cuántos archivos se descargan a la vez.
const CONCURRENCY: usize = 16;

#[derive(Debug, Clone)]
pub struct DlTask {
    pub url: String,
    pub path: PathBuf,
    pub sha1: Option<String>,
    pub size: Option<u64>,
}

#[derive(Clone, Serialize)]
pub struct Progress<'a> {
    pub instance: &'a str,
    pub stage: &'a str,
    pub current: u64,
    pub total: u64,
}

pub fn http() -> &'static reqwest::Client {
    static CLIENT: OnceLock<reqwest::Client> = OnceLock::new();
    CLIENT.get_or_init(|| {
        reqwest::Client::builder()
            .user_agent(concat!("TiquiLauncher/", env!("CARGO_PKG_VERSION")))
            .connect_timeout(Duration::from_secs(15))
            .timeout(Duration::from_secs(300))
            .build()
            .expect("no se pudo crear el cliente HTTP")
    })
}

pub async fn fetch_json<T: DeserializeOwned>(url: &str) -> Result<T> {
    let res = http()
        .get(url)
        .send()
        .await
        .with_context(|| tr!("No se pudo conectar a {url}", "Couldn't connect to {url}"))?
        .error_for_status()?;
    Ok(res.json::<T>().await?)
}

pub fn emit_progress(app: &AppHandle, instance: &str, stage: &str, current: u64, total: u64) {
    let _ = app.emit(
        "progress",
        Progress {
            instance,
            stage,
            current,
            total,
        },
    );
}

pub fn sha1_hex(bytes: &[u8]) -> String {
    format!("{:x}", Sha1::digest(bytes))
}

/// Un archivo se descarga si no existe o si su tamaño no coincide.
/// (Comprobar el SHA1 de miles de archivos en cada arranque sería lento;
/// el hash se verifica siempre al descargar.)
async fn needs_download(t: &DlTask) -> bool {
    match tokio::fs::metadata(&t.path).await {
        Ok(meta) => t.size.is_some_and(|s| s != meta.len()),
        Err(_) => true,
    }
}

async fn try_download(t: &DlTask) -> Result<()> {
    let bytes = http().get(&t.url).send().await?.error_for_status()?.bytes().await?;
    if let Some(expected) = &t.sha1 {
        let got = sha1_hex(&bytes);
        if !got.eq_ignore_ascii_case(expected) {
            bail!(crate::i18n::t("el archivo llegó dañado (hash incorrecto)", "the file arrived damaged (wrong hash)"));
        }
    }
    if let Some(parent) = t.path.parent() {
        tokio::fs::create_dir_all(parent).await?;
    }
    static COUNTER: AtomicU64 = AtomicU64::new(0);
    let mut tmp = t.path.clone().into_os_string();
    tmp.push(format!(".{}-{}.part", std::process::id(), COUNTER.fetch_add(1, Ordering::Relaxed)));
    tokio::fs::write(&tmp, &bytes).await?;
    if let Err(e) = tokio::fs::rename(&tmp, &t.path).await {
        let _ = tokio::fs::remove_file(&tmp).await;
        // Si el archivo ya está en su sitio y completo (por ejemplo, otro proceso
        // lo descargó y Java lo tiene abierto), no es un error.
        let ok = tokio::fs::metadata(&t.path).await.is_ok_and(|m| m.len() == bytes.len() as u64);
        if !ok {
            return Err(e.into());
        }
    }
    Ok(())
}

async fn download_one(t: &DlTask) -> Result<()> {
    let mut last = None;
    for attempt in 0..3u64 {
        match try_download(t).await {
            Ok(()) => return Ok(()),
            Err(e) => {
                last = Some(e);
                tokio::time::sleep(Duration::from_millis(400 * (attempt + 1))).await;
            }
        }
    }
    Err(last.unwrap()).with_context(|| tr!("Fallo al descargar {}", "Failed to download {}", t.url))
}

pub async fn download_all(app: &AppHandle, instance: &str, stage: &str, tasks: Vec<DlTask>) -> Result<()> {
    let mut seen = HashSet::new();
    let mut pending = Vec::new();
    for t in tasks {
        if seen.insert(t.path.clone()) && needs_download(&t).await {
            pending.push(t);
        }
    }

    let total = pending.len() as u64;
    emit_progress(app, instance, stage, 0, total);
    if total == 0 {
        return Ok(());
    }

    let done = AtomicU64::new(0);
    let step = (total / 100).max(1);
    let results: Vec<Result<()>> = stream::iter(pending)
        .map(|t: DlTask| {
            let done = &done;
            async move {
                let r = download_one(&t).await;
                let d = done.fetch_add(1, Ordering::Relaxed) + 1;
                if d % step == 0 || d == total {
                    emit_progress(app, instance, stage, d, total);
                }
                r
            }
        })
        .buffer_unordered(CONCURRENCY)
        .collect()
        .await;

    for r in results {
        r?;
    }
    Ok(())
}
