// Prevents additional console window on Windows in release, DO NOT REMOVE!!
#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]

fn main() {
    // Linux: WebKitGTK deja la ventana en blanco con algunos drivers (NVIDIA, Wayland)
    // si usa el renderizador DMA-BUF. Se apaga, salvo que la persona ya lo haya elegido.
    #[cfg(target_os = "linux")]
    if std::env::var_os("WEBKIT_DISABLE_DMABUF_RENDERER").is_none() {
        // SAFETY: todavía no hay otros hilos; nadie más lee el entorno a la vez.
        unsafe { std::env::set_var("WEBKIT_DISABLE_DMABUF_RENDERER", "1") };
    }
    tiquilauncher_lib::run()
}
