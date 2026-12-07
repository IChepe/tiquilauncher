<script lang="ts">
  import { openUrl } from "@tauri-apps/plugin-opener";
  import { app } from "$lib/state.svelte";
  import Icon from "./Icon.svelte";
  import Modal from "./Modal.svelte";
  import { t } from "$lib/i18n.svelte";

  const info = app.manualFiles!;

  function close() {
    app.manualFiles = null;
  }
</script>

<Modal title={t("Casi listo: {name}", { name: info.name })} onclose={close} width={520}>
  <p class="muted">
    {info.files.length === 1
      ? t("El modpack se instaló, pero este mod no permite descargarse desde launchers (lo decide su autor en CurseForge). Descárgalo desde su página y ponlo en la carpeta mods de la instancia.")
      : t("El modpack se instaló, pero estos {n} mods no permiten descargarse desde launchers (lo decide su autor en CurseForge). Descárgalos desde su página y ponlos en la carpeta mods de la instancia.", { n: info.files.length })}
  </p>
  <ul class="files">
    {#each info.files as f}
      <li>
        <span>{f.name}</span>
        {#if f.url}<button class="btn sm" onclick={() => openUrl(f.url)}><Icon name="external" size={13} /> {t("Abrir")}</button>{/if}
      </li>
    {/each}
  </ul>
  {#snippet footer()}
    <button class="btn" onclick={() => app.openFolder(info.instance)}><Icon name="folder" size={15} /> {t("Abrir carpeta")}</button>
    <button class="btn primary" onclick={close}>{t("Entendido")}</button>
  {/snippet}
</Modal>

<style>
  p {
    margin: 0;
    line-height: 1.5;
    font-size: 13px;
  }
  p b {
    color: var(--text);
  }
  .files {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: 6px;
    max-height: 280px;
    overflow: auto;
  }
  li {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    padding: 8px 12px;
    border-radius: 10px;
    background: var(--surface-2);
    font-size: 13px;
  }
</style>
