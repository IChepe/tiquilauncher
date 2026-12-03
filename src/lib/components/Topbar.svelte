<script lang="ts">
  import { app } from "$lib/state.svelte";
  import WindowControls from "./WindowControls.svelte";
  import Icon from "./Icon.svelte";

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
  <span class="title" data-tauri-drag-region>{titles[app.view]}</span>
  <form class="search" onsubmit={submit}>
    <Icon name="search" size={16} />
    <input bind:value={q} placeholder="Buscar mods, modpacks y data packs…" />
  </form>
  <div class="drag" data-tauri-drag-region></div>
  <WindowControls />
</header>

<style>
  .top {
    height: 56px;
    flex-shrink: 0;
    display: flex;
    align-items: center;
    gap: 16px;
    padding-left: 24px;
    border-bottom: 1px solid var(--border);
  }
  .title {
    font-weight: 700;
    font-size: 15px;
    min-width: 80px;
  }
  .search {
    display: flex;
    align-items: center;
    gap: 10px;
    width: 380px;
    padding: 0 14px;
    border-radius: 10px;
    color: var(--muted);
    background: var(--surface);
    border: 1px solid var(--border);
  }
  .search:focus-within {
    border-color: var(--accent);
  }
  .search input {
    flex: 1;
    border: 0;
    padding: 9px 0;
    background: transparent;
    font-size: 13px;
  }
  .drag {
    flex: 1;
    align-self: stretch;
  }
</style>
