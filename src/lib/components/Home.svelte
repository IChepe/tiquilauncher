<script lang="ts">
  import { app } from "$lib/state.svelte";
  import { api, loaderName, type ProjectHit } from "$lib/api";
  import HeroArt from "./HeroArt.svelte";
  import Icon from "./Icon.svelte";
  import InstanceIcon from "./InstanceIcon.svelte";
  import PlayButton from "./PlayButton.svelte";
  import ProjectCard from "./ProjectCard.svelte";

  const sel = $derived(app.selected);
  const row = $derived(app.instances.slice(0, 4));
  let featured = $state<ProjectHit[]>([]);
  const featuredKind = $derived(sel && sel.loader !== "vanilla" ? "mod" : "modpack");

  function ago(ms?: number | null) {
    if (!ms) return "todavía no la has jugado";
    const min = Math.round((Date.now() - ms) / 60000);
    if (min < 1) return "hace un momento";
    if (min < 60) return `hace ${min} min`;
    const h = Math.round(min / 60);
    if (h < 24) return `hace ${h} h`;
    return `hace ${Math.round(h / 24)} días`;
  }

  // Lo más descargado en Modrinth para la instancia elegida.
  $effect(() => {
    const kind = featuredKind;
    const version = sel?.version ?? null;
    const loader = sel?.loader ?? null;
    api
      .search("", kind, kind === "mod" ? version : null, kind === "mod" ? loader : null, "downloads", 0)
      .then((r) => (featured = r.hits.slice(0, 3)))
      .catch(() => (featured = []));
    if (sel) app.loadInstalled(sel.id);
  });
</script>

<section class="home">
  <div class="hero">
    <HeroArt theme={app.settings.theme} />
    <div class="hero-content">
      <p class="eyebrow">{app.theme.eyebrow}</p>
      <h1>{app.theme.greeting(app.playerName)}</h1>
      {#if sel}
        <p class="sub">Última partida: {sel.name} · {sel.version} {loaderName(sel.loader)} · {ago(sel.lastPlayed)}</p>
        <div class="actions">
          <PlayButton instance={sel} big />
          <button class="btn glass" onclick={() => (app.view = "instances")}>Mis instancias</button>
        </div>
      {:else}
        <p class="sub">Crea tu primera instancia o instala un modpack para empezar.</p>
        <div class="actions">
          <button class="btn primary big" onclick={() => (app.showNewInstance = true)}><Icon name="plus" /> Nueva instancia</button>
          <button class="btn glass" onclick={() => app.browse("modpack", null)}>Ver modpacks</button>
        </div>
      {/if}
    </div>
    {#if sel}
      <span class="hero-chip">{loaderName(sel.loader)}{sel.loaderVersion ? ` ${sel.loaderVersion}` : ""} · {Math.round(app.settings.ramMb / 1024)} GB RAM</span>
    {/if}
  </div>

  {#if row.length}
    <div class="section-head">
      <h2>Tus instancias</h2>
      <button class="link" onclick={() => (app.view = "instances")}>Ver todas</button>
    </div>
    <div class="inst-row">
      {#each row as inst (inst.id)}
        <div
          class="card inst"
          class:selected={sel?.id === inst.id}
          role="button"
          tabindex="0"
          onclick={() => (app.selectedId = inst.id)}
          ondblclick={() => app.openInstance(inst.id)}
          onkeydown={(e) => e.key === "Enter" && (app.selectedId = inst.id)}
        >
          <InstanceIcon name={inst.name} url={inst.iconUrl} index={inst.accent} size={46} />
          <div class="inst-info">
            <strong>{inst.name}</strong>
            <small>{inst.version} · {loaderName(inst.loader)}</small>
          </div>
          <PlayButton instance={inst} mini />
        </div>
      {/each}
    </div>
  {/if}

  {#if featured.length}
    <div class="section-head">
      <h2>{featuredKind === "mod" ? `Populares para ${sel?.name}` : "Modpacks populares en Modrinth"}</h2>
      <button class="link" onclick={() => app.browse(featuredKind, sel?.id ?? null)}>Explorar todo</button>
    </div>
    <div class="featured">
      {#each featured as hit, i (hit.project_id)}
        <ProjectCard {hit} kind={featuredKind} target={sel} index={i + 1} />
      {/each}
    </div>
  {/if}
</section>

<style>
  .home {
    display: flex;
    flex-direction: column;
    gap: 18px;
  }
  .hero {
    position: relative;
    height: 280px;
    flex-shrink: 0;
    border-radius: 20px;
    overflow: hidden;
    display: flex;
    align-items: center;
  }
  .hero-content {
    position: relative;
    padding: 0 40px;
  }
  .eyebrow {
    margin: 0 0 6px;
    color: var(--hero-eyebrow);
    font-size: 12px;
    font-weight: 700;
    letter-spacing: 0.14em;
  }
  h1 {
    margin: 0 0 8px;
    font-size: 42px;
    font-weight: 800;
    letter-spacing: -0.025em;
    line-height: 1.08;
    color: var(--hero-text);
  }
  .sub {
    margin: 0 0 22px;
    color: var(--hero-muted);
    font-size: 15px;
  }
  .actions {
    display: flex;
    gap: 10px;
    align-items: center;
  }
  .btn.glass {
    height: 50px;
    padding: 0 20px;
    border-radius: 12px;
    color: var(--hero-text);
    background: rgba(255, 255, 255, 0.1);
    border: 1px solid rgba(255, 255, 255, 0.18);
    backdrop-filter: blur(6px);
  }
  .btn.glass:hover {
    background: rgba(255, 255, 255, 0.18);
  }
  .btn.big {
    height: 50px;
    padding: 0 22px;
    border-radius: 12px;
  }
  .hero-chip {
    position: absolute;
    right: 24px;
    bottom: 20px;
    padding: 6px 12px;
    border-radius: 999px;
    font-size: 12px;
    color: #fff;
    background: rgba(0, 0, 0, 0.4);
    backdrop-filter: blur(6px);
  }
  .section-head {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-top: 4px;
  }
  h2 {
    margin: 0;
    font-size: 17px;
    font-weight: 700;
  }
  .link {
    color: var(--accent);
    font-size: 13px;
    font-weight: 600;
  }
  .inst-row {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 14px;
  }
  .inst {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px;
    cursor: pointer;
    transition: border-color 0.15s, transform 0.15s;
  }
  .inst:hover {
    transform: translateY(-2px);
    border-color: var(--border-strong);
  }
  .inst.selected {
    border-color: color-mix(in srgb, var(--accent) 55%, transparent);
  }
  .inst-info {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 2px;
  }
  .inst-info strong {
    font-size: 14px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .inst-info small {
    color: var(--muted);
    font-size: 12px;
  }
  .featured {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 14px;
  }
  .featured :global(.project) {
    flex-wrap: wrap;
  }
  .featured :global(.project .action) {
    width: 100%;
  }
  .featured :global(.project .action .btn) {
    width: 100%;
  }
</style>
