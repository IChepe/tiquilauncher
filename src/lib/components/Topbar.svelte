<script lang="ts">
  import { app } from "$lib/state.svelte";
  import WindowControls from "./WindowControls.svelte";
  import Icon from "./Icon.svelte";
  import { t } from "$lib/i18n.svelte";

  const titles: Record<string, string> = {
    home: "Inicio",
    instances: "Instancias",
    instance: "Instancia",
    explore: "Explorar",
    skins: "Skins",
    settings: "Ajustes",
  };
  let q = $state("");

  function submit(e: SubmitEvent) {
    e.preventDefault();
    app.browse(app.explore.kind, app.explore.target ?? app.selected?.id ?? null, q.trim());
    q = "";
  }
</script>

<header class="top" data-tauri-drag-region>
  <span class="title" data-tauri-drag-region>{t(titles[app.view])}</span>
  <form class="search" onsubmit={submit}>
    <Icon name="search" size={16} />
    <input bind:value={q} placeholder={t("Buscar mods, modpacks y data packs…")} />
  </form>
  <div class="drag" data-tauri-drag-region></div>
  <button class="console" class:on={app.consoleOpen} title={t("Consola del juego")} onclick={() => (app.consoleOpen = !app.consoleOpen)}>
    <Icon name="terminal" size={16} />
  </button>
  <WindowControls />
</header>

<style>
  /* Medidas del Figma: alto 56, padding izquierdo 24, separación 16. */
  .top {
    height: 56px;
    flex-shrink: 0;
    display: flex;
    align-items: center;
    gap: 16px;
    padding-left: 24px;
    background: var(--topbar-bg);
    border-bottom: 1px solid var(--border);
  }
  .title {
    font-weight: var(--strong-weight);
    font-size: 15px;
  }
  .search {
    display: flex;
    align-items: center;
    gap: 10px;
    width: 380px;
    padding: 0 14px;
    border-radius: 10px;
    color: var(--muted);
    background: var(--search-bg);
    border: 1px solid var(--search-border);
  }
  .search:focus-within {
    border-color: var(--accent);
  }
  .search input {
    flex: 1;
    border: 0;
    border-radius: 0;
    padding: 9px 0;
    background: transparent;
    font-size: 13px;
  }
  .search input::placeholder {
    color: var(--muted);
  }
  .drag {
    flex: 1;
    align-self: stretch;
  }
  .console {
    width: 36px;
    height: 36px;
    display: grid;
    place-items: center;
    border-radius: 10px;
    color: var(--muted);
    margin-right: 6px;
  }
  .console:hover,
  .console.on {
    color: var(--text);
    background: var(--nav-active);
  }
</style>
