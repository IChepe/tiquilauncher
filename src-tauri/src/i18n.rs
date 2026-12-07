//! Idioma de los mensajes del backend (errores y progreso).
//! La interfaz avisa con `set_language` cuál está activo; por defecto, español.

use std::sync::atomic::{AtomicBool, Ordering};

static ENGLISH: AtomicBool = AtomicBool::new(false);

pub fn set(lang: &str) {
    ENGLISH.store(lang == "en", Ordering::Relaxed);
}

pub fn is_en() -> bool {
    ENGLISH.load(Ordering::Relaxed)
}

/// Texto fijo en el idioma activo: `t("Hola", "Hello")`.
pub fn t(es: &'static str, en: &'static str) -> &'static str {
    if is_en() { en } else { es }
}

/// Como `format!`, con una versión por idioma: `tr!("Falta {x}", "Missing {x}")`.
#[macro_export]
macro_rules! tr {
    ($es:literal, $en:literal $(, $arg:expr)* $(,)?) => {
        if $crate::i18n::is_en() { format!($en $(, $arg)*) } else { format!($es $(, $arg)*) }
    };
}
