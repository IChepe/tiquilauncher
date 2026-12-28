<script lang="ts">
  import { onMount } from "svelte";
  import { openUrl } from "@tauri-apps/plugin-opener";
  import { api, type Loader, type VersionEntry } from "$lib/api";
  import { app } from "$lib/state.svelte";
  import Modal from "./Modal.svelte";
  import { t } from "$lib/i18n.svelte";

  let name = $state("");
  let version = $state("");
  type Kind = Loader | "tiquiclient";
  let loader = $state<Kind>("fabric");
  const isClient = $derived(loader === "tiquiclient");
  let clientVersions = $state<string[]>([]);
  let snapshots = $state(app.settings.showSnapshots);
  let versions = $state<VersionEntry[]>([]);
  let loading = $state(true);
  let saving = $state(false);
  let error = $state<string | null>(null);

  const loaders: { id: Kind; label: string; desc: string }[] = [
    { id: "tiquiclient", label: "TiquiClient", desc: "Mods PvP, HUD y FPS Boost" },
    { id: "vanilla", label: "Vanilla", desc: "El juego tal cual" },
    { id: "fabric", label: "Fabric", desc: "Mods ligeros y rápidos" },
    { id: "quilt", label: "Quilt", desc: "Compatible con Fabric" },
    { id: "neoforge", label: "NeoForge", desc: "Mods grandes, versiones nuevas" },
    { id: "forge", label: "Forge", desc: "El clásico de los mods" },
  ];
  // Forge pide que quien automatice su instalación invite a apoyarlos.
  const FORGE_SUPPORT = "https://www.patreon.com/LexManos/";

  // Cada cargador existe solo para algunas versiones: la lista se limita a esas.
  let available = $state<Record<string, Set<string>>>({});
  let loadingLoader = $state(false);
  const ready = $derived(loader === "vanilla" || isClient || !!available[loader]);
  const shown = $derived(
    loader === "vanilla" ? versions : isClient ? versions.filter((v) => clientVersions.includes(v.id)) : versions.filter((v) => available[loader]?.has(v.id)),
  );
  const busy = $derived(loading || loadingLoader);

  /** Si la versión elegida no existe para este cargador, pasa a la más nueva que sí. */
  function fix() {
    if (!shown.some((v) => v.id === version)) version = (shown.find((v) => v.type === "release") ?? shown[0])?.id ?? "";
  }

  async function pick(id: Kind) {
    loader = id;
    error = null;
    if (!ready) {
      loadingLoader = true;
      try {
        available[id] = new Set(await api.loaderVersions(id));
      } catch (e) {
        if (loader === id) error = t("No se pudo consultar qué versiones tiene {loader}. Revisa tu internet y vuelve a tocarlo.", { loader: loaders.find((l) => l.id === id)?.label ?? id });
        console.error(e);
      }
      if (loader !== id) return; // ya eligió otro
      loadingLoader = false;
    }
    loadingLoader = false;
    fix();
  }

  async function load() {
    loading = true;
    error = null;
    try {
      if (!clientVersions.length) clientVersions = await api.tiquiclientVersions().catch(() => []);
      versions = await api.versions(snapshots);
      await pick(loader);
    } catch (e) {
      error = String(e);
    } finally {
      loading = false;
    }
  }

  onMount(load);

  async function submit(e: SubmitEvent) {
    e.preventDefault();
    if (!version) return;
    saving = true;
    error = null;
    try {
      if (isClient) {
        await app.create(name.trim() || `TiquiClient ${version}`, version, "fabric", "tiquiclient");
      } else {
        const label = loader === "vanilla" ? "" : ` ${loaders.find((l) => l.id === loader)?.label}`;
        await app.create(name.trim() || `Minecraft ${version}${label}`, version, loader as Loader);
      }
      app.showNewInstance = false;
      app.view = "home";
    } catch (err) {
      error = String(err);
    } finally {
      saving = false;
    }
  }

  function close() {
    app.showNewInstance = false;
  }
</script>

<Modal title={t("Nueva instancia")} onclose={close} width={480}>
  <form id="new-inst" onsubmit={submit}>
    <label class="field">
      <span>{t("Nombre")}</span>
      <!-- svelte-ignore a11y_autofocus -->
      <input bind:value={name} placeholder={version ? (isClient ? `TiquiClient ${version}` : `Minecraft ${version}`) : t("Mi mundo")} maxlength="40" autofocus />
    </label>

    <div class="field">
      <span>{t("Tipo")}</span>
      <div class="loaders">
        {#each loaders as l}
          <button type="button" class="loader" class:on={loader === l.id} class:client={l.id === "tiquiclient"} onclick={() => pick(l.id)}>
            <strong>{l.label}{#if l.id === "tiquiclient"}<span class="badge">{t("Nuevo")}</span>{/if}</strong>
            <small>{t(l.desc)}</small>
          </button>
        {/each}
      </div>
    </div>

    {#if isClient}
      <p class="note">
        {#if version === "1.8.9"}
          {t("Minecraft 1.8.9 con el menú de TiquiClient (Shift derecho): FPS, CPS, Keystrokes, Zoom, Freelook, mira propia y más. En esta versión no hay FPS Boost: los mods de rendimiento no existen para la 1.8.9.")}
        {:else}
          {t("Minecraft con Fabric y el menú de TiquiClient (Shift derecho): FPS, CPS, Keystrokes, Zoom, Freelook, mira propia y más. La primera vez se descargan Fabric API, Sodium, Lithium, FerriteCore y EntityCulling desde Modrinth.")}
        {/if}
      </p>
    {/if}

    {#if loader === "forge" || loader === "neoforge"}
      <p class="note">
        {t("La primera vez que abras la instancia se instala {loader} con su instalador oficial (tarda un minuto).", { loader: loader === "forge" ? "Forge" : "NeoForge" })}
        {#if loader === "forge"}
          {t("Forge se mantiene con donaciones:")}
          <button type="button" class="linkish" onclick={() => openUrl(FORGE_SUPPORT)}>{t("apóyalos en Patreon")}</button>.
        {/if}
      </p>
    {/if}

    <label class="field">
      <span>{t("Versión de Minecraft")}</span>
      <select bind:value={version} disabled={busy || !shown.length}>
        {#if busy}<option>{t("Cargando versiones…")}</option>{/if}
        {#each shown as v (v.id)}
          <option value={v.id}>{v.id}{v.type === "snapshot" ? "  (snapshot)" : ""}</option>
        {/each}
      </select>
    </label>

    {#if !isClient}
      <label class="check">
        <input type="checkbox" bind:checked={snapshots} onchange={load} />
        <span>{t("Mostrar snapshots")}</span>
      </label>
    {/if}

    {#if error}<p class="error">{error}</p>{/if}
  </form>
  {#snippet footer()}
    <button type="button" class="btn" onclick={close}>{t("Cancelar")}</button>
    <button type="submit" form="new-inst" class="btn primary" disabled={!version || saving || busy}>
      {saving ? t("Creando…") : t("Crear instancia")}
    </button>
  {/snippet}
</Modal>

<style>
  form {
    display: flex;
    flex-direction: column;
    gap: 16px;
  }
  .field {
    display: flex;
    flex-direction: column;
    gap: 7px;
  }
  .field > span {
    font-size: 12px;
    color: var(--muted);
    font-weight: 600;
  }
  .loaders {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 8px;
  }
  .loader {
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 2px;
    padding: 10px 12px;
    border-radius: 12px;
    text-align: left;
    background: var(--surface-2);
    border: 1.5px solid transparent;
    transition: border-color 0.15s;
  }
  .note {
    margin: -6px 0 0;
    font-size: 12px;
    color: var(--muted);
  }
  .linkish {
    padding: 0;
    font: inherit;
    color: var(--accent);
    text-decoration: underline;
  }
  .loader small {
    font-size: 11px;
    color: var(--muted);
  }
  .loader strong {
    display: flex;
    align-items: center;
    gap: 6px;
  }
  .badge {
    font-size: 9px;
    font-weight: 800;
    text-transform: uppercase;
    letter-spacing: 0.04em;
    padding: 2px 6px;
    border-radius: 999px;
    background: var(--accent);
    color: var(--on-accent, #fff);
  }
  .loader.client:not(.on) {
    border-color: color-mix(in srgb, var(--accent) 35%, transparent);
  }
  .loader.on {
    border-color: var(--accent);
    background: var(--accent-soft);
  }
  .check {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 13px;
  }
  .check input {
    accent-color: var(--accent);
    width: 16px;
    height: 16px;
  }
  .error {
    margin: 0;
    color: var(--danger);
    font-size: 13px;
  }
</style>
