<script lang="ts">
  import { app } from "$lib/state.svelte";
  import { instanceKind } from "$lib/api";
  import Icon from "./Icon.svelte";
  import InstanceIcon from "./InstanceIcon.svelte";
  import PlayButton from "./PlayButton.svelte";
  import { t } from "$lib/i18n.svelte";
</script>

<section>
  <header class="head">
    <div>
      <h1 class="h1">{t("Instancias")}</h1>
      <p class="muted">{t("Cada instancia tiene sus propios mundos, mods y ajustes.")}</p>
    </div>
    <div class="head-actions">
      <button class="btn" disabled={app.importing} onclick={() => app.importModpack()} title={t("Abrir un .mrpack de Modrinth o un .zip de CurseForge")}>
        <Icon name="upload" size={16} /> {app.importing ? (app.progress["import:modpack"]?.stage ?? t("Importando…")) : t("Importar modpack")}
      </button>
      <button class="btn" onclick={() => app.browse("modpack", null)}><Icon name="download" size={16} /> {t("Instalar modpack")}</button>
      <button class="btn primary" onclick={() => (app.showNewInstance = true)}><Icon name="plus" size={16} /> {t("Nueva instancia")}</button>
    </div>
  </header>

  <div class="grid">
    {#each app.instances as inst (inst.id)}
      <div class="card inst" role="button" tabindex="0" onclick={() => app.openInstance(inst.id)} onkeydown={(e) => e.key === "Enter" && app.openInstance(inst.id)}>
        <div class="top">
          <InstanceIcon name={inst.name} url={inst.iconUrl} data={inst.iconData} index={inst.accent} size={56} />
          <div class="info">
            <strong>{inst.name}</strong>
            <div class="tags">
              <span class="tag">{inst.version}</span>
              <span class="tag" class:loader={inst.loader !== "vanilla"}>{instanceKind(inst)}</span>
              {#if app.running[inst.id]}<span class="tag live">● {t("En juego")}</span>{/if}
            </div>
          </div>
        </div>
        <footer>
          <PlayButton instance={inst} />
          <span class="spacer"></span>
          <span class="open">{t("Gestionar")} <Icon name="chevron" size={14} /></span>
        </footer>
      </div>
    {/each}
    <button class="card new" onclick={() => (app.showNewInstance = true)}>
      <Icon name="plus" size={26} />
      <span>{t("Nueva instancia")}</span>
    </button>
  </div>
</section>

<style>
  .head {
    display: flex;
    justify-content: space-between;
    align-items: flex-end;
    margin-bottom: 22px;
  }
  .head p {
    margin: 6px 0 0;
  }
  .head-actions {
    display: flex;
    gap: 8px;
  }
  .grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(290px, 1fr));
    gap: 14px;
  }
  .inst {
    display: flex;
    flex-direction: column;
    cursor: pointer;
    transition: border-color 0.15s, transform 0.15s;
  }
  .inst:hover {
    transform: translateY(-2px);
    border-color: var(--border-strong);
  }
  .top {
    display: flex;
    gap: 14px;
    align-items: center;
    padding: 16px;
  }
  .info {
    display: flex;
    flex-direction: column;
    gap: 7px;
    min-width: 0;
  }
  .info strong {
    font-size: 15px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .tags {
    display: flex;
    gap: 6px;
    flex-wrap: wrap;
  }
  .tag {
    font-size: 11px;
    padding: 3px 8px;
    border-radius: 6px;
    background: var(--surface-2);
    color: var(--muted);
  }
  .tag.loader,
  .tag.live {
    color: var(--accent);
    background: var(--accent-soft);
  }
  footer {
    display: flex;
    align-items: center;
    padding: 12px 16px;
    border-top: 1px solid var(--border);
  }
  .spacer {
    flex: 1;
  }
  .open {
    display: flex;
    align-items: center;
    gap: 4px;
    font-size: 12px;
    color: var(--muted);
  }
  .new {
    min-height: 150px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    gap: 8px;
    color: var(--muted);
    border-style: dashed;
    background: transparent;
  }
  .new:hover {
    color: var(--accent);
    border-color: var(--accent);
  }
</style>
