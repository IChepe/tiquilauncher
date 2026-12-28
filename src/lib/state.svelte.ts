import { listen } from "@tauri-apps/api/event";
import { check, type Update } from "@tauri-apps/plugin-updater";
import { relaunch } from "@tauri-apps/plugin-process";
import { open, save } from "@tauri-apps/plugin-dialog";
import {
  api,
  type Account,
  type AuthStatus,
  type ContentKind,
  type GameLog,
  type GameState,
  type Instance,
  type ManualFile,
  type PlayStyle,
  type Progress,
  type Settings,
  type Source,
} from "./api";
import { applyTheme, THEMES, type ThemeId } from "./themes";
import { i18n, systemLang, t, type LangSetting } from "./i18n.svelte";

export type View = "home" | "instances" | "instance" | "explore" | "skins" | "settings";
const MAX_LOG_LINES = 3000;

class AppState {
  view = $state<View>("home");
  /** Skin elegida en la ventana de NameMC ("skin:<hash>" / "player:<nombre>"), pendiente de abrir en "Tu skin". */
  namemcPick = $state<string | null>(null);
  instances = $state<Instance[]>([]);
  settings = $state<Settings>({ ramMb: 4096, javaPath: null, javaArgs: "", showSnapshots: false, theme: "bosque", animations: true, capes: true, playStyle: "tiqui", language: "" });
  info = $state({ version: "", curseforge: false });
  /** Cuenta premium. Sin ella se puede explorar el launcher, pero no jugar. */
  account = $state<Account | null>(null);
  showLogin = $state(false);
  authStatus = $state<AuthStatus | null>(null);

  selectedId = $state<string | null>(null);
  detailId = $state<string | null>(null);
  explore = $state<{ source: Source; kind: ContentKind; query: string; target: string | null; index: string }>({
    source: "modrinth",
    kind: "mod",
    query: "",
    target: null,
    index: "relevance",
  });

  progress = $state<Record<string, Progress>>({});
  busy = $state<Record<string, boolean>>({});
  running = $state<Record<string, boolean>>({});
  logs = $state<Record<string, string[]>>({});
  consoleOpen = $state(false);
  showNewInstance = $state(false);
  toast = $state<{ kind: "error" | "ok"; text: string } | null>(null);

  selected = $derived(this.instances.find((i) => i.id === this.selectedId) ?? this.instances[0] ?? null);
  detail = $derived(this.instances.find((i) => i.id === this.detailId) ?? null);
  theme = $derived(THEMES[this.settings.theme] ?? THEMES.bosque);
  playerName = $derived(this.account?.name ?? t("Jugador"));

  async init() {
    await listen<string>("namemc-pick", (e) => {
      this.namemcPick = e.payload;
      this.view = "skins";
    });
    await listen<Progress>("progress", (e) => {
      this.progress[e.payload.instance] = e.payload;
    });
    await listen<GameLog>("game-log", (e) => {
      const list = (this.logs[e.payload.instance] ??= []);
      list.push(e.payload.line);
      if (list.length > MAX_LOG_LINES) list.splice(0, list.length - MAX_LOG_LINES);
    });
    await listen<GameState>("game-state", (e) => {
      const { instance, running, code } = e.payload;
      this.running[instance] = running;
      if (!running && code !== null && code !== 0) {
        this.notify("error", t("El juego se cerró con un error (código {code}). Revisa la consola.", { code }));
        this.consoleOpen = true;
      }
    });
    await listen<AuthStatus>("auth-status", (e) => {
      this.authStatus = e.payload;
      if (e.payload.state === "done" && e.payload.account) {
        this.account = e.payload.account;
        this.showLogin = false;
        this.notify("ok", t("¡Pura vida, {name}! Sesión iniciada.", { name: e.payload.account.name }));
      }
    });

    const [instances, settings, running, info, account] = await Promise.all([
      api.listInstances(),
      api.getSettings(),
      api.running(),
      api.appInfo(),
      api.getAccount(),
    ]);
    this.instances = instances;
    this.settings = settings;
    this.info = info;
    this.account = account;
    applyTheme(settings.theme);
    await this.applyLanguage(settings.language ?? "");
    for (const id of running) this.running[id] = true;
    // Busca actualizaciones al abrir (en segundo plano), cada 6 horas y al volver a la ventana
    // (como mucho cada 15 minutos), para no perderse una versión si el launcher queda abierto.
    this.checkUpdate();
    setInterval(() => this.checkUpdate(), 6 * 60 * 60 * 1000);
    window.addEventListener("focus", () => {
      if (Date.now() - this.#lastCheck > 15 * 60 * 1000) this.checkUpdate();
    });
  }

  async refresh() {
    this.instances = await api.listInstances();
  }

  notify(kind: "error" | "ok", text: string) {
    this.toast = { kind, text };
    const current = this.toast;
    setTimeout(() => {
      if (this.toast === current) this.toast = null;
    }, kind === "error" ? 7000 : 3000);
  }

  async setCapes(on: boolean) {
    const next = { ...this.settings, capes: on };
    this.settings = next;
    try {
      await api.saveSettings(next);
    } catch (e) {
      this.notify("error", String(e));
    }
  }

  async setPlayStyle(style: PlayStyle) {
    const next = { ...this.settings, playStyle: style };
    this.settings = next;
    try {
      await api.saveSettings(next);
    } catch (e) {
      this.notify("error", String(e));
    }
  }

  async setAnimations(on: boolean) {
    const next = { ...this.settings, animations: on };
    this.settings = next;
    try {
      await api.saveSettings(next);
    } catch (e) {
      this.notify("error", String(e));
    }
  }

  /** Activa el idioma en la interfaz y en los mensajes del backend. */
  async applyLanguage(lang: LangSetting) {
    i18n.lang = lang || systemLang();
    document.documentElement.lang = i18n.lang;
    try {
      await api.setLanguage(i18n.lang);
    } catch {
      // Un backend viejo sin este comando no debe impedir abrir el launcher.
    }
  }

  async setLanguage(lang: LangSetting) {
    const next = { ...this.settings, language: lang };
    this.settings = next;
    await this.applyLanguage(lang);
    try {
      await api.saveSettings(next);
    } catch (e) {
      this.notify("error", String(e));
    }
  }

  async setTheme(id: ThemeId) {
    applyTheme(id);
    const next = { ...this.settings, theme: id };
    this.settings = next;
    try {
      await api.saveSettings(next);
    } catch (e) {
      this.notify("error", String(e));
    }
  }

  async play(id: string) {
    if (this.busy[id] || this.running[id]) return;
    // Solo cuentas premium pueden jugar.
    if (!this.account) {
      this.showLogin = true;
      return;
    }
    this.busy[id] = true;
    this.logs[id] = [];
    try {
      await api.launch(id);
      await this.refresh();
    } catch (e) {
      this.notify("error", String(e));
    } finally {
      this.busy[id] = false;
      delete this.progress[id];
    }
  }

  async stop(id: string) {
    await api.stop(id);
  }

  async openFolder(id: string) {
    try {
      await api.openFolder(id);
    } catch (e) {
      this.notify("error", String(e));
    }
  }

  async create(name: string, version: string, loader: Instance["loader"], client: string | null = null) {
    const inst = await api.createInstance(name, version, loader, client);
    await this.refresh();
    this.selectedId = inst.id;
    return inst;
  }

  async remove(id: string) {
    try {
      await api.deleteInstance(id);
      if (this.selectedId === id) this.selectedId = null;
      if (this.detailId === id) {
        this.detailId = null;
        this.view = "instances";
      }
      await this.refresh();
    } catch (e) {
      this.notify("error", String(e));
    }
  }

  openInstance(id: string) {
    this.detailId = id;
    this.selectedId = id;
    this.view = "instance";
  }

  browse(kind: ContentKind, target: string | null, query = "", source: Source = this.explore.source) {
    this.explore = { ...this.explore, source, kind, target, query };
    this.view = "explore";
  }

  // ---------- Modrinth ----------

  installing = $state<Record<string, boolean>>({});
  /** project_ids instalados, por instancia. */
  installedIds = $state<Record<string, string[]>>({});
  worldPicker = $state<{ instance: string; project: string; title: string } | null>(null);
  /** Mods de un modpack de CurseForge que el autor no deja descargar automáticamente. */
  manualFiles = $state<{ instance: string; name: string; files: ManualFile[] } | null>(null);

  async loadInstalled(instanceId: string) {
    const kinds: ContentKind[] = ["mod", "resourcepack", "shader"];
    try {
      const all = await Promise.all(kinds.map((k) => api.listContent(instanceId, k)));
      this.installedIds[instanceId] = all.flat().flatMap((c) => (c.projectId ? [c.projectId] : []));
    } catch {
      this.installedIds[instanceId] = [];
    }
  }

  isInstalled(instanceId: string | null | undefined, project: string) {
    return !!instanceId && (this.installedIds[instanceId] ?? []).includes(project);
  }

  /** Modpack esperando que el usuario elija cargador y versión. */
  packPicker = $state<{ project: string; title: string } | null>(null);

  async install(
    project: string,
    title: string,
    kind: ContentKind,
    target: Instance | null,
    world: string | null = null,
    version: string | null = null,
  ) {
    if (this.installing[project]) return;
    if (kind === "modpack" && !version) {
      this.packPicker = { project, title };
      return;
    }
    if (kind === "datapack" && target && !world) {
      this.worldPicker = { instance: target.id, project, title };
      return;
    }
    if (kind !== "modpack" && !target) {
      this.notify("error", t("Primero crea o elige una instancia donde instalarlo."));
      return;
    }
    this.installing[project] = true;
    try {
      if (kind === "modpack") {
        const { instance: inst, manual } = await api.installModpack(project, version);
        await this.refresh();
        this.selectedId = inst.id;
        if (manual.length) this.manualFiles = { instance: inst.id, name: inst.name, files: manual };
        else this.notify("ok", t("Modpack \"{name}\" listo para jugar.", { name: inst.name }));
      } else {
        const done = await api.install(target!.id, project, kind, world);
        await this.loadInstalled(target!.id);
        const deps = done.length - 1;
        const extra = deps > 1 ? t(" (+{n} dependencias)", { n: deps }) : deps === 1 ? t(" (+1 dependencia)") : "";
        this.notify("ok", t("{title} instalado en {target}{extra}.", { title, target: target!.name, extra }));
      }
    } catch (e) {
      this.notify("error", String(e));
    } finally {
      this.installing[project] = false;
      delete this.progress[`install:${project}`];
    }
  }

  // ---------- Importar / exportar modpacks (.mrpack y CurseForge .zip) ----------

  importing = $state(false);
  exporting = $state<string | null>(null);

  async importModpack() {
    if (this.importing) return;
    const path = await open({
      multiple: false,
      filters: [{ name: t("Modpack de Modrinth o CurseForge"), extensions: ["mrpack", "zip"] }],
    });
    if (!path || Array.isArray(path)) return;
    this.importing = true;
    try {
      const { instance: inst, manual } = await api.importModpack(path);
      await this.refresh();
      this.selectedId = inst.id;
      if (manual.length) this.manualFiles = { instance: inst.id, name: inst.name, files: manual };
      else this.notify("ok", t("Modpack \"{name}\" importado y listo para jugar.", { name: inst.name }));
    } catch (e) {
      this.notify("error", String(e));
    } finally {
      this.importing = false;
      delete this.progress["import:modpack"];
    }
  }

  async exportModpack(inst: Instance, format: "modrinth" | "curseforge") {
    if (this.exporting) return;
    const ext = format === "modrinth" ? "mrpack" : "zip";
    const safe = inst.name.replace(/[\\/:*?"<>|]/g, "_").trim() || "modpack";
    const path = await save({
      defaultPath: `${safe}.${ext}`,
      filters: [{ name: format === "modrinth" ? "Modrinth (.mrpack)" : "CurseForge (.zip)", extensions: [ext] }],
    });
    if (!path) return;
    this.exporting = inst.id;
    try {
      await api.exportModpack(inst.id, format, path);
      this.notify("ok", t("Modpack exportado en {path}", { path }));
    } catch (e) {
      this.notify("error", String(e));
    } finally {
      this.exporting = null;
      delete this.progress[`export:${inst.id}`];
    }
  }

  // ---------- Actualizaciones del launcher ----------

  update = $state<{ version: string; notes: string; status: "available" | "downloading" | "error"; pct: number | null } | null>(null);
  updateDismissed = $state(false);
  #pending: Update | null = null;
  #lastCheck = 0;

  /** Revisa GitHub Releases. `manual` = el usuario tocó "Buscar actualizaciones". */
  async checkUpdate(manual = false) {
    // No interrumpir una descarga en curso.
    if (this.update?.status === "downloading") return;
    this.#lastCheck = Date.now();
    try {
      const u = await check();
      if (u) {
        // Si es la misma versión que ya avisamos, se respeta que la persona haya cerrado el aviso.
        const isNew = this.update?.version !== u.version;
        this.#pending = u;
        this.update = { version: u.version, notes: u.body ?? "", status: "available", pct: null };
        if (isNew) this.updateDismissed = false;
      } else if (manual) {
        this.notify("ok", t("Tienes la última versión ({version}). ¡Pura vida!", { version: this.info.version }));
      }
    } catch (e) {
      if (manual) this.notify("error", t("No se pudo revisar si hay actualizaciones: {e}", { e: String(e) }));
    }
  }

  async installUpdate() {
    const u = this.#pending;
    if (!u || !this.update) return;
    if (Object.values(this.running).some(Boolean)) {
      this.notify("error", t("Cierra el juego antes de actualizar el launcher."));
      return;
    }
    this.update.status = "downloading";
    this.update.pct = null;
    let total = 0;
    let got = 0;
    try {
      await u.downloadAndInstall((ev) => {
        if (ev.event === "Started") total = ev.data.contentLength ?? 0;
        else if (ev.event === "Progress") {
          got += ev.data.chunkLength;
          if (this.update && total) this.update.pct = Math.min(100, Math.round((got / total) * 100));
        }
      });
      // En Windows el instalador cierra el launcher solo; en otros sistemas reiniciamos.
      await relaunch();
    } catch (e) {
      if (this.update) this.update.status = "error";
      this.notify("error", t("No se pudo actualizar: {e}", { e: String(e) }));
    }
  }

  async logout() {
    await api.logout();
    this.account = null;
    this.authStatus = null;
  }
}

export const app = new AppState();
