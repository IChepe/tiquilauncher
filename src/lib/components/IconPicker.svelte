<script lang="ts">
  import { onMount } from "svelte";
  import { open } from "@tauri-apps/plugin-dialog";
  import { api, type Instance } from "$lib/api";
  import { app } from "$lib/state.svelte";
  import { imageToIcon, loadIcons, type IconGroup, type RenderedIcon } from "$lib/icons";
  import Icon from "./Icon.svelte";
  import Modal from "./Modal.svelte";
  import { t } from "$lib/i18n.svelte";

  let { instance, onclose }: { instance: Instance; onclose: () => void } = $props();

  const tabs: { id: IconGroup; label: string }[] = [
    { id: "block", label: "Bloques" },
    { id: "item", label: "Objetos" },
    { id: "mob", label: "Mobs" },
  ];
  let tab = $state<IconGroup>("block");
  let icons = $state<RenderedIcon[] | null>(null);
  let error = $state<string | null>(null);
  let saving = $state(false);

  const shown = $derived((icons ?? []).filter((i) => i.def.group === tab));
  const progress = $derived(app.progress["icons"]);

  onMount(() => {
    loadIcons()
      .then((r) => (icons = r))
      .catch((e) => (error = String(e)));
  });

  async function choose(data: string | null) {
    saving = true;
    try {
      await api.setInstanceIcon(instance.id, data);
      await app.refresh();
      onclose();
    } catch (e) {
      app.notify("error", String(e));
    } finally {
      saving = false;
    }
  }

  async function upload() {
    const path = await open({ multiple: false, filters: [{ name: t("Imagen"), extensions: ["png", "jpg", "jpeg", "webp", "gif"] }] });
    if (typeof path !== "string") return;
    try {
      const src = await api.readImageFile(path);
      await choose(await imageToIcon(src));
    } catch (e) {
      app.notify("error", String(e));
    }
  }
</script>

<Modal title={t("Ícono de {name}", { name: instance.name })} {onclose} width={560}>
  <div class="tabs">
    {#each tabs as tb}
      <button class:active={tab === tb.id} onclick={() => (tab = tb.id)}>{t(tb.label)}</button>
    {/each}
  </div>

  {#if error}
    <p class="error">{error}</p>
  {:else if !icons}
    <div class="loading">
      <span class="spinner"></span>
      <span class="muted">
        {progress?.total ? t("Descargando texturas del juego… {pct}%", { pct: Math.round((progress.current / progress.total) * 100) }) : t("Leyendo texturas del juego…")}
      </span>
    </div>
  {:else}
    <div class="grid">
      {#each shown as ic (ic.def.id)}
        <button class="cell" title={t(ic.def.name)} disabled={saving} onclick={() => choose(ic.data)}>
          <img src={ic.data} alt={t(ic.def.name)} />
        </button>
      {/each}
    </div>
    <p class="hint">{t("Las texturas salen del Minecraft que ya descargaste. Pasa el mouse sobre un ícono para ver su nombre.")}</p>
  {/if}

  {#snippet footer()}
    {#if instance.iconData}
      <button class="btn danger" disabled={saving} onclick={() => choose(null)}><Icon name="trash" size={15} /> {t("Quitar ícono")}</button>
    {/if}
    <span class="spacer"></span>
    <button class="btn" disabled={saving} onclick={upload}><Icon name="upload" size={15} /> {t("Subir imagen…")}</button>
    <button class="btn" onclick={onclose}>{t("Cerrar")}</button>
  {/snippet}
</Modal>

<style>
  .tabs {
    align-self: flex-start;
  }
  .grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(56px, 1fr));
    gap: 8px;
    max-height: 340px;
    overflow: auto;
    padding: 2px;
  }
  .cell {
    aspect-ratio: 1;
    display: grid;
    place-items: center;
    border-radius: 12px;
    background: var(--surface-2);
    border: 1.5px solid transparent;
    transition: border-color 0.12s, transform 0.12s;
  }
  .cell:hover:not(:disabled) {
    border-color: var(--accent);
    transform: translateY(-2px);
  }
  .cell img {
    width: 36px;
    height: 36px;
    image-rendering: pixelated;
  }
  .loading {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 30px 0;
    justify-content: center;
  }
  .hint {
    margin: 0;
    font-size: 12px;
    color: var(--faint);
  }
  .error {
    margin: 0;
    color: var(--danger);
    font-size: 13px;
  }
  .spacer {
    flex: 1;
  }
</style>
