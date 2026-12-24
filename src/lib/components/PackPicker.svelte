<script lang="ts">
  import { onMount } from "svelte";
  import { openUrl } from "@tauri-apps/plugin-opener";
  import { app } from "$lib/state.svelte";
  import { api, loaderName, type PackVersion } from "$lib/api";
  import Modal from "./Modal.svelte";
  import { t } from "$lib/i18n.svelte";

  const FORGE_SUPPORT = "https://www.patreon.com/LexManos/";
  const ORDER = ["fabric", "quilt", "forge", "neoforge"];

  const pick = app.packPicker!;
  let versions = $state<PackVersion[] | null>(null);
  let loader = $state("");
  let game = $state("");
  let chosen = $state("");

  /** Ordena versiones de Minecraft de la más nueva a la más vieja (1.21.1 > 1.20.4 > 1.20). */
  function cmpGame(a: string, b: string) {
    const pa = a.split(/[.-]/).map((x) => parseInt(x) || 0);
    const pb = b.split(/[.-]/).map((x) => parseInt(x) || 0);
    for (let i = 0; i < Math.max(pa.length, pb.length); i++) {
      const d = (pb[i] ?? 0) - (pa[i] ?? 0);
      if (d) return d;
    }
    return 0;
  }

  const loaders = $derived(
    versions ? ORDER.filter((l) => versions!.some((v) => v.loaders.includes(l))) : [],
  );
  const games = $derived(
    versions
      ? [...new Set(versions.filter((v) => v.loaders.includes(loader)).flatMap((v) => v.gameVersions))].sort(cmpGame)
      : [],
  );
  const shown = $derived(
    versions ? versions.filter((v) => v.loaders.includes(loader) && (!game || v.gameVersions.includes(game))) : [],
  );

  onMount(async () => {
    try {
      versions = await api.modpackVersions(pick.project);
      // Por defecto: lo mismo que antes, la versión más reciente.
      const latest = versions[0];
      if (latest) {
        loader = ORDER.find((l) => latest.loaders.includes(l)) ?? latest.loaders[0] ?? "";
        game = [...latest.gameVersions].sort(cmpGame)[0] ?? "";
        chosen = latest.id;
      }
    } catch (e) {
      app.notify("error", String(e));
      close();
    }
  });

  function setLoader(l: string) {
    loader = l;
    game = games[0] ?? "";
    chosen = shown[0]?.id ?? "";
  }

  function setGame() {
    chosen = shown[0]?.id ?? "";
  }

  function close() {
    app.packPicker = null;
  }

  function confirm() {
    if (!chosen) return;
    close();
    app.install(pick.project, pick.title, "modpack", null, null, chosen);
  }

  function when(d: string) {
    const date = new Date(d);
    return isNaN(date.getTime()) ? "" : date.toLocaleDateString();
  }
</script>

<Modal title={t("Instalar {title}", { title: pick.title })} width={520} onclose={close}>
  {#if versions === null}
    <span class="spinner"></span>
  {:else if !versions.length}
    <p class="muted">{t("Este modpack no tiene versiones para Fabric, Quilt, Forge ni NeoForge.")}</p>
  {:else}
    <div class="field">
      <span>{t("Cargador de mods")}</span>
      <div class="loaders">
        {#each loaders as l}
          <button type="button" class="chip" class:on={loader === l} onclick={() => setLoader(l)}>{loaderName(l)}</button>
        {/each}
      </div>
    </div>

    {#if loader === "forge"}
      <p class="note">
        {t("Forge se mantiene con donaciones:")}
        <button type="button" class="linkish" onclick={() => openUrl(FORGE_SUPPORT)}>{t("apóyalos en Patreon")}</button>.
      </p>
    {/if}

    <label class="field">
      <span>{t("Versión de Minecraft")}</span>
      <select bind:value={game} onchange={setGame}>
        {#each games as g (g)}
          <option value={g}>{g}</option>
        {/each}
      </select>
    </label>

    <div class="field">
      <span>{t("Versión del modpack")}</span>
      <div class="list">
        {#each shown as v, i (v.id)}
          <label class="row" class:on={chosen === v.id}>
            <input type="radio" name="packversion" value={v.id} bind:group={chosen} />
            <span class="name">{v.number || v.name}</span>
            {#if i === 0 && v.id === versions[0].id}<span class="badge">{t("Más reciente")}</span>{/if}
            <small>{when(v.date)}</small>
          </label>
        {:else}
          <p class="muted">{t("No hay versiones para esa combinación.")}</p>
        {/each}
      </div>
    </div>
  {/if}
  {#snippet footer()}
    <button class="btn" onclick={close}>{t("Cancelar")}</button>
    <button class="btn primary" disabled={!chosen} onclick={confirm}>{t("Crear instancia")}</button>
  {/snippet}
</Modal>

<style>
  .field {
    display: flex;
    flex-direction: column;
    gap: 6px;
    margin-bottom: 14px;
  }
  .field > span {
    font-size: 13px;
    color: var(--muted);
  }
  .loaders {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
  }
  .chip {
    padding: 8px 14px;
    border-radius: 999px;
    background: var(--surface-2);
    border: 1px solid transparent;
    color: var(--text);
    font: inherit;
    cursor: pointer;
  }
  .chip.on {
    border-color: var(--accent);
    color: var(--accent);
  }
  .list {
    display: flex;
    flex-direction: column;
    gap: 6px;
    max-height: 260px;
    overflow: auto;
  }
  .row {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 10px 12px;
    border-radius: 10px;
    background: var(--surface-2);
    border: 1px solid transparent;
    cursor: pointer;
  }
  .row.on {
    border-color: var(--accent);
  }
  .row input {
    accent-color: var(--accent);
  }
  .row .name {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
  .row small {
    color: var(--muted);
    font-size: 12px;
  }
  .badge {
    font-size: 11px;
    padding: 2px 8px;
    border-radius: 999px;
    background: var(--accent);
    color: var(--accent-text, #fff);
  }
  .note {
    margin: -6px 0 12px;
    font-size: 12px;
    color: var(--muted);
  }
  .linkish {
    padding: 0;
    font: inherit;
    color: var(--accent);
    background: none;
    border: none;
    cursor: pointer;
    text-decoration: underline;
  }
  p {
    margin: 0;
    line-height: 1.5;
  }
</style>
