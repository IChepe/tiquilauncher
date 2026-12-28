<script lang="ts">
  import { app } from "$lib/state.svelte";
  import { api, instanceKind, type ContentItem, type ContentKind } from "$lib/api";
  import Icon from "./Icon.svelte";
  import InstanceIcon from "./InstanceIcon.svelte";
  import PlayButton from "./PlayButton.svelte";
  import IconPicker from "./IconPicker.svelte";
  import InstanceJava from "./InstanceJava.svelte";
  import { t } from "$lib/i18n.svelte";

  const inst = $derived(app.detail);
  const tabs: { kind: ContentKind; label: string }[] = [
    { kind: "mod", label: "Mods" },
    { kind: "resourcepack", label: "Resource packs" },
    { kind: "shader", label: "Shaders" },
  ];
  let tab = $state<ContentKind>("mod");
  let items = $state<ContentItem[]>([]);
  let loading = $state(false);
  let confirmDelete = $state(false);
  let filter = $state("");
  let pickIcon = $state(false);
  let javaOpen = $state(false);
  let exportMenu = $state(false);

  const visible = $derived(items.filter((i) => i.title.toLowerCase().includes(filter.toLowerCase())));

  async function load() {
    if (!inst) return;
    loading = true;
    try {
      items = await api.listContent(inst.id, tab);
    } catch (e) {
      app.notify("error", String(e));
    } finally {
      loading = false;
    }
  }

  $effect(() => {
    inst?.id;
    tab;
    // recargar cuando termina una instalación
    app.installedIds[inst?.id ?? ""];
    load();
  });

  async function toggle(item: ContentItem) {
    if (!inst) return;
    try {
      await api.toggleContent(inst.id, tab, item.file, !item.enabled);
      item.enabled = !item.enabled;
    } catch (e) {
      app.notify("error", String(e));
    }
  }

  async function remove(item: ContentItem) {
    if (!inst) return;
    try {
      await api.deleteContent(inst.id, tab, item.file);
      items = items.filter((i) => i !== item);
      app.loadInstalled(inst.id);
    } catch (e) {
      app.notify("error", String(e));
    }
  }
</script>

{#if inst}
  <section>
    <button class="back" onclick={() => (app.view = "instances")}><Icon name="back" size={16} /> {t("Instancias")}</button>

    <header class="head card">
      <button class="icon-btn" title={t("Cambiar ícono")} onclick={() => (pickIcon = true)}>
        <InstanceIcon name={inst.name} url={inst.iconUrl} data={inst.iconData} index={inst.accent} size={72} />
        <span class="pencil"><Icon name="pencil" size={12} /></span>
      </button>
      <div class="info">
        <h1 class="h1">{inst.name}</h1>
        <div class="tags">
          <span class="tag">Minecraft {inst.version}</span>
          {#if inst.ramMb}<span class="tag">{Math.round(inst.ramMb / 1024)} GB RAM</span>{/if}
          <span class="tag" class:loader={inst.loader !== "vanilla"}>{instanceKind(inst)} {inst.client ? "" : (inst.loaderVersion ?? "")}</span>
        </div>
      </div>
      <div class="actions">
        <button class="btn icon" title={t("Memoria y Java")} aria-label={t("Memoria y Java")} onclick={() => (javaOpen = true)}><Icon name="sliders" /></button>
        <button class="btn icon" title={t("Abrir carpeta")} onclick={() => app.openFolder(inst.id)}><Icon name="folder" /></button>
        <div class="export">
          <button class="btn" disabled={app.exporting === inst.id} onclick={() => (exportMenu = !exportMenu)}>
            <Icon name="upload" size={16} />
            {app.exporting === inst.id ? (app.progress[`export:${inst.id}`]?.stage ?? t("Exportando…")) : t("Exportar")}
          </button>
          {#if exportMenu}
            <div class="menu card">
              <button onclick={() => { exportMenu = false; app.exportModpack(inst, "modrinth"); }}>
                <strong>Modrinth</strong><span>.mrpack</span>
              </button>
              <button onclick={() => { exportMenu = false; app.exportModpack(inst, "curseforge"); }}>
                <strong>CurseForge</strong><span>.zip</span>
              </button>
            </div>
          {/if}
        </div>
        {#if confirmDelete}
          <button class="btn danger" onclick={() => app.remove(inst.id)}>{t("¿Borrar todo?")}</button>
        {:else}
          <button class="btn icon danger" title={t("Eliminar instancia")} onclick={() => (confirmDelete = true)}><Icon name="trash" /></button>
        {/if}
        <PlayButton instance={inst} big />
      </div>
    </header>

    <div class="bar">
      <div class="tabs">
        {#each tabs as tb}
          <button class:active={tab === tb.kind} onclick={() => (tab = tb.kind)}>{t(tb.label)}</button>
        {/each}
      </div>
      <input class="filter" placeholder={t("Filtrar…")} bind:value={filter} />
      <span class="spacer"></span>
      <button class="btn primary" onclick={() => app.browse(tab, inst.id)}><Icon name="plus" size={16} /> {t("Agregar {what}", { what: t(tabs.find((tb) => tb.kind === tab)?.label ?? "").toLowerCase() })}</button>
    </div>

    {#if tab === "mod" && inst.loader === "vanilla"}
      <div class="card empty">
        <Icon name="cube" size={30} />
        <strong>{t("Esta instancia es Vanilla")}</strong>
        <span>{t("Para usar mods crea una instancia con Fabric, Quilt, NeoForge o Forge.")}</span>
        <button class="btn primary" onclick={() => (app.showNewInstance = true)}>{t("Nueva instancia con mods")}</button>
      </div>
    {:else if loading && !items.length}
      <div class="empty"><span class="spinner"></span></div>
    {:else if !visible.length}
      <div class="card empty">
        <Icon name="compass" size={30} />
        <strong>{filter ? t("Nada coincide con el filtro") : t("Todavía no hay nada aquí")}</strong>
        {#if !filter}<button class="btn soft" onclick={() => app.browse(tab, inst.id)}>{t("Buscar en Modrinth")}</button>{/if}
      </div>
    {:else}
      <div class="list card">
        {#each visible as item (item.file)}
          <div class="row" class:off={!item.enabled}>
            <InstanceIcon name={item.title} url={item.iconUrl} index={item.title.length} size={38} />
            <div class="row-info">
              <strong>{item.title}</strong>
              <small>{item.file}</small>
            </div>
            <button class="switch" class:on={item.enabled} title={item.enabled ? t("Desactivar") : t("Activar")} aria-label={t("Activar o desactivar")} onclick={() => toggle(item)}></button>
            <button class="btn icon danger" title={t("Eliminar")} onclick={() => remove(item)}><Icon name="trash" size={16} /></button>
          </div>
        {/each}
      </div>
    {/if}
  </section>
  {#if javaOpen}<InstanceJava instance={inst} onclose={() => (javaOpen = false)} />{/if}
  {#if pickIcon}<IconPicker instance={inst} onclose={() => (pickIcon = false)} />{/if}
{/if}

<style>
  .back {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    color: var(--muted);
    font-weight: 600;
    margin-bottom: 14px;
  }
  .back:hover {
    color: var(--text);
  }
  .head {
    display: flex;
    align-items: center;
    gap: 18px;
    padding: 20px;
    margin-bottom: 18px;
  }
  .icon-btn {
    position: relative;
    border-radius: 18px;
    transition: transform 0.12s;
  }
  .icon-btn:hover {
    transform: scale(1.04);
  }
  .pencil {
    position: absolute;
    right: -4px;
    bottom: -4px;
    width: 24px;
    height: 24px;
    display: grid;
    place-items: center;
    border-radius: 50%;
    color: var(--on-accent);
    background: var(--accent);
    box-shadow: 0 0 0 3px var(--surface);
  }
  .info {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 8px;
  }
  .tags {
    display: flex;
    gap: 6px;
  }
  .tag {
    font-size: 12px;
    padding: 3px 9px;
    border-radius: 6px;
    background: var(--surface-2);
    color: var(--muted);
  }
  .tag.loader {
    color: var(--accent);
    background: var(--accent-soft);
  }
  .export {
    position: relative;
  }
  .export .menu {
    position: absolute;
    top: calc(100% + 6px);
    right: 0;
    z-index: 20;
    display: flex;
    flex-direction: column;
    min-width: 190px;
    padding: 6px;
    gap: 2px;
  }
  .export .menu button {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 12px;
    padding: 9px 12px;
    border-radius: 8px;
    text-align: left;
  }
  .export .menu button:hover {
    background: var(--hover, rgba(255, 255, 255, 0.06));
  }
  .export .menu span {
    opacity: 0.6;
    font-size: 12px;
  }
  .actions {
    display: flex;
    gap: 8px;
    align-items: center;
  }
  .bar {
    display: flex;
    gap: 10px;
    align-items: center;
    margin-bottom: 14px;
  }
  .filter {
    width: 200px;
    padding: 8px 12px;
  }
  .spacer {
    flex: 1;
  }
  .list {
    overflow: hidden;
  }
  .row {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 10px 14px;
    border-bottom: 1px solid var(--border);
  }
  .row:last-child {
    border-bottom: 0;
  }
  .row.off {
    opacity: 0.55;
  }
  .row-info {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
  }
  .row-info strong {
    font-size: 14px;
  }
  .row-info small {
    color: var(--faint);
    font-size: 11px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
</style>
