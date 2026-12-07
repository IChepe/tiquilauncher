<script lang="ts">
  import { app } from "$lib/state.svelte";
  import { api, loaderName, type ContentKind, type ProjectHit } from "$lib/api";
  import Icon from "./Icon.svelte";
  import ProjectCard from "./ProjectCard.svelte";
  import { t } from "$lib/i18n.svelte";

  const kinds: { kind: ContentKind; label: string }[] = [
    { kind: "mod", label: "Mods" },
    { kind: "modpack", label: "Modpacks" },
    { kind: "resourcepack", label: "Resource packs" },
    { kind: "shader", label: "Shaders" },
    { kind: "datapack", label: "Data packs" },
  ];
  const sorts = [
    { id: "relevance", label: "Relevancia" },
    { id: "downloads", label: "Más descargados" },
    { id: "follows", label: "Más seguidos" },
    { id: "updated", label: "Actualizados" },
    { id: "newest", label: "Nuevos" },
  ];

  let hits = $state<ProjectHit[]>([]);
  let total = $state(0);
  let loading = $state(false);
  let error = $state<string | null>(null);
  let query = $state(app.explore.query);
  let debounce: ReturnType<typeof setTimeout>;
  let requestId = 0;

  const target = $derived(app.instances.find((i) => i.id === app.explore.target) ?? null);
  const needsTarget = $derived(app.explore.kind !== "modpack");

  // Si no hay instancia elegida, se usa la seleccionada en Inicio.
  $effect(() => {
    if (needsTarget && !app.explore.target && app.selected) app.explore.target = app.selected.id;
  });
  $effect(() => {
    if (target) app.loadInstalled(target.id);
  });
  // La búsqueda desde la barra superior actualiza la caja.
  $effect(() => {
    query = app.explore.query;
  });

  async function search(reset: boolean) {
    const id = ++requestId;
    loading = true;
    error = null;
    const kind = app.explore.kind;
    const filterBy = kind !== "modpack" ? target : null;
    try {
      const r = await api.search(
        app.explore.source,
        app.explore.query,
        kind,
        filterBy?.version ?? null,
        kind === "mod" ? (filterBy?.loader ?? null) : null,
        app.explore.index,
        reset ? 0 : hits.length,
      );
      if (id !== requestId) return;
      hits = reset ? r.hits : [...hits, ...r.hits];
      total = r.total_hits;
    } catch (e) {
      if (id === requestId) error = String(e);
    } finally {
      if (id === requestId) loading = false;
    }
  }

  const cfMissing = $derived(app.explore.source === "curseforge" && !app.info.curseforge);

  $effect(() => {
    app.explore.source;
    app.explore.kind;
    app.explore.query;
    app.explore.index;
    target?.id;
    if (cfMissing) {
      hits = [];
      return;
    }
    search(true);
  });

  function onInput() {
    clearTimeout(debounce);
    debounce = setTimeout(() => (app.explore.query = query.trim()), 300);
  }
</script>

<section class="explore">
  <div class="bar">
    <div class="tabs kinds">
      {#each kinds as k}
        <button class:active={app.explore.kind === k.kind} onclick={() => (app.explore.kind = k.kind)}>{t(k.label)}</button>
      {/each}
    </div>
    <div class="tabs sources" role="group" aria-label={t("Fuente")}>
      <button class:active={app.explore.source === "modrinth"} onclick={() => (app.explore.source = "modrinth")}>
        <span class="dot mr"></span> Modrinth
      </button>
      <button class:active={app.explore.source === "curseforge"} onclick={() => (app.explore.source = "curseforge")}>
        <span class="dot cf"></span> CurseForge
      </button>
    </div>
  </div>

  <div class="filters">
    <label class="search">
      <Icon name="search" size={16} />
      <input bind:value={query} oninput={onInput} placeholder={app.explore.source === "curseforge" ? t("Buscar en CurseForge…") : t("Buscar en Modrinth…")} />
    </label>
    {#if needsTarget}
      <label class="field">
        <span>{t("Instalar en")}</span>
        <select bind:value={app.explore.target}>
          {#if !app.instances.length}<option value={null}>{t("No tienes instancias")}</option>{/if}
          {#each app.instances as inst (inst.id)}
            <option value={inst.id}>{inst.name} · {inst.version} {loaderName(inst.loader)}</option>
          {/each}
        </select>
      </label>
    {/if}
    <label class="field">
      <span>{t("Ordenar")}</span>
      <select bind:value={app.explore.index}>
        {#each sorts as s}<option value={s.id}>{t(s.label)}</option>{/each}
      </select>
    </label>
  </div>

  {#if app.explore.kind === "mod" && target?.loader === "vanilla"}
    <div class="notice">
      <Icon name="cube" size={18} />
      <span><b>{target.name}</b> {t("es Vanilla y no puede usar mods. Elige una instancia con Fabric, Quilt, NeoForge o Forge, o crea una nueva.")}</span>
      <button class="btn sm" onclick={() => (app.showNewInstance = true)}>{t("Nueva instancia")}</button>
    </div>
  {:else if needsTarget && target}
    <p class="hint">{t("Mostrando solo lo compatible con")} <b>{target.name}</b> (Minecraft {target.version}{app.explore.kind === "mod" ? ` · ${loaderName(target.loader)}` : ""}).</p>
  {:else if app.explore.kind === "modpack"}
    <p class="hint">{t("Instalar un modpack crea una instancia nueva con todo listo. Se soportan modpacks de Fabric, Quilt, NeoForge y Forge.")}</p>
  {/if}

  {#if cfMissing}
    <div class="card empty">
      <span class="dot cf big"></span>
      <strong>{t("CurseForge no está activado en esta versión")}</strong>
      <span>{t("CurseForge exige una API key que se agrega al compilar TiquiLauncher. Mientras tanto puedes usar Modrinth.")}</span>
      <button class="btn soft" onclick={() => (app.explore.source = "modrinth")}>{t("Usar Modrinth")}</button>
    </div>
  {:else if error}
    <div class="card empty">
      <strong>{t("No se pudo conectar con {source}", { source: app.explore.source === "curseforge" ? "CurseForge" : "Modrinth" })}</strong>
      <span>{error}</span>
      <button class="btn" onclick={() => search(true)}><Icon name="refresh" size={16} /> {t("Reintentar")}</button>
    </div>
  {:else if !hits.length && !loading}
    <div class="card empty"><Icon name="search" size={28} /><strong>{t("Sin resultados")}</strong></div>
  {:else}
    <div class="results">
      {#each hits as hit, i (hit.project_id)}
        <ProjectCard {hit} kind={app.explore.kind} {target} index={i} />
      {/each}
    </div>
    {#if loading}
      <div class="empty"><span class="spinner"></span></div>
    {:else if hits.length < total}
      <div class="more"><button class="btn" onclick={() => search(false)}>{t("Cargar más")}</button></div>
    {/if}
  {/if}
</section>

<style>
  .explore {
    display: flex;
    flex-direction: column;
    gap: 14px;
  }
  .bar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 12px;
    flex-wrap: wrap;
  }
  .sources button {
    display: flex;
    align-items: center;
    gap: 7px;
  }
  .dot {
    width: 9px;
    height: 9px;
    border-radius: 50%;
    flex-shrink: 0;
  }
  .dot.mr {
    background: #1bd96a;
  }
  .dot.cf {
    background: #f16436;
  }
  .dot.big {
    width: 28px;
    height: 28px;
  }
  .filters {
    display: flex;
    gap: 10px;
    align-items: center;
  }
  .search {
    flex: 1;
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 0 14px;
    border-radius: var(--radius-sm);
    background: var(--surface);
    border: 1px solid var(--border);
    color: var(--muted);
  }
  .search:focus-within {
    border-color: var(--accent);
  }
  .search input {
    flex: 1;
    border: 0;
    background: transparent;
    padding: 10px 0;
  }
  .field {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 12px;
    color: var(--muted);
  }
  .field select {
    max-width: 280px;
    padding: 9px 10px;
  }
  .hint {
    margin: -4px 0 0;
    font-size: 12.5px;
    color: var(--muted);
  }
  .hint b {
    color: var(--text);
  }
  .notice {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 12px 14px;
    border-radius: 12px;
    font-size: 13px;
    color: var(--text);
    background: var(--accent-soft);
  }
  .notice span {
    flex: 1;
  }
  .results {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(460px, 1fr));
    gap: 12px;
  }
  .more {
    display: flex;
    justify-content: center;
    padding: 6px 0 12px;
  }
</style>
