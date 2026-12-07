<script lang="ts">
  import { app } from "$lib/state.svelte";
  import { formatCount, type ContentKind, type Instance, type ProjectHit } from "$lib/api";
  import Icon from "./Icon.svelte";
  import InstanceIcon from "./InstanceIcon.svelte";
  import { t } from "$lib/i18n.svelte";

  let { hit, kind, target, index = 0 }: { hit: ProjectHit; kind: ContentKind; target: Instance | null; index?: number } = $props();

  const installing = $derived(!!app.installing[hit.project_id]);
  const installed = $derived(kind !== "modpack" && app.isInstalled(target?.id, hit.project_id));
  const progress = $derived(app.progress[`install:${hit.project_id}`]);
  const pct = $derived(progress && progress.total > 0 ? Math.round((progress.current / progress.total) * 100) : null);
  const tags = $derived(hit.categories.filter((c) => !["fabric", "quilt", "forge", "neoforge", "minecraft"].includes(c)).slice(0, 2));
</script>

<article class="card project">
  <InstanceIcon name={hit.title} url={hit.icon_url} {index} size={56} />
  <div class="info">
    <div class="title-row">
      <strong title={hit.title}>{hit.title}</strong>
      <span class="by">{t("por {author}", { author: hit.author })}</span>
    </div>
    <p>{hit.description}</p>
    <div class="meta">
      <span class="chip"><Icon name="download" size={12} /> {formatCount(hit.downloads)}</span>
      <span class="chip"><Icon name="heart" size={12} /> {formatCount(hit.follows)}</span>
      {#each tags as tag}<span class="chip">{tag}</span>{/each}
    </div>
  </div>
  <div class="action">
    {#if installing}
      <div class="installing">
        <span class="spinner"></span>
        <small>{progress?.stage ?? t("Instalando")}{pct !== null ? ` · ${pct}%` : ""}</small>
      </div>
    {:else if installed}
      <span class="done"><Icon name="check" size={15} /> {t("Instalado")}</span>
    {:else}
      <button class="btn soft" onclick={() => app.install(hit.project_id, hit.title, kind, target)}>
        <Icon name="download" size={15} /> {kind === "modpack" ? t("Crear instancia") : t("Instalar")}
      </button>
    {/if}
  </div>
</article>

<style>
  .project {
    display: flex;
    gap: 14px;
    padding: 14px;
    align-items: flex-start;
    transition: border-color 0.15s;
  }
  .project:hover {
    border-color: var(--border-strong);
  }
  .info {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 5px;
  }
  .title-row {
    display: flex;
    align-items: baseline;
    gap: 8px;
    min-width: 0;
  }
  strong {
    font-size: 15px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .by {
    font-size: 12px;
    color: var(--muted);
    white-space: nowrap;
  }
  p {
    margin: 0;
    font-size: 12.5px;
    line-height: 1.45;
    color: var(--muted);
    display: -webkit-box;
    -webkit-line-clamp: 2;
    line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
  }
  .meta {
    display: flex;
    gap: 6px;
    flex-wrap: wrap;
    margin-top: 2px;
  }
  .chip {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    padding: 3px 8px;
    border-radius: 6px;
    font-size: 11px;
    color: var(--muted);
    background: var(--surface-2);
  }
  .action {
    align-self: center;
  }
  .installing {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 6px;
    width: 120px;
    text-align: center;
  }
  .installing small {
    font-size: 11px;
    color: var(--muted);
    line-height: 1.3;
  }
  .done {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 13px;
    font-weight: 600;
    color: var(--accent);
    padding: 0 6px;
  }
</style>
