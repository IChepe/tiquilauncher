fn main() {
    // API key de CurseForge: CurseForge no permite publicarla, así que vive en un
    // archivo local ignorado por git (src-tauri/curseforge.key) y se mete en el
    // ejecutable al compilar. También se puede pasar con la variable TIQUI_CF_API_KEY.
    println!("cargo:rerun-if-changed=curseforge.key");
    println!("cargo:rerun-if-env-changed=TIQUI_CF_API_KEY");
    if std::env::var("TIQUI_CF_API_KEY").map(|k| k.trim().is_empty()).unwrap_or(true) {
        if let Ok(key) = std::fs::read_to_string("curseforge.key") {
            let key = key.trim();
            if !key.is_empty() {
                println!("cargo:rustc-env=TIQUI_CF_API_KEY={key}");
            }
        }
    }
    tauri_build::build()
}
