<script lang="ts">
  import { app } from "$lib/state.svelte";
  import { api, formatCount, instanceKind, type ProjectHit } from "$lib/api";
  import HeroArt from "./HeroArt.svelte";
  import Icon from "./Icon.svelte";
  import InstanceIcon from "./InstanceIcon.svelte";
  import PlayButton from "./PlayButton.svelte";
  import FrogMark from "./FrogMark.svelte";
  import { t } from "$lib/i18n.svelte";

  const sel = $derived(app.selected);
  const row = $derived(app.instances.slice(0, 4));
  let featured = $state<ProjectHit[]>([]);
  const featuredKind = $derived(sel && sel.loader !== "vanilla" ? "mod" : "modpack");

  function ago(ms?: number | null) {
    if (!ms) return t("todavía sin jugar");
    const min = Math.round((Date.now() - ms) / 60000);
    if (min < 1) return t("hace un momento");
    if (min < 60) return t("hace {n} min", { n: min });
    const h = Math.round(min / 60);
    if (h < 24) return h === 1 ? t("hace 1 hora") : t("hace {n} horas", { n: h });
    const d = Math.round(h / 24);
    return d === 1 ? t("hace 1 día") : t("hace {n} días", { n: d });
  }

  let modCount = $state<number | null>(null);
  $effect(() => {
    const s = sel;
    modCount = null;
    if (s && s.loader !== "vanilla") api.listContent(s.id, "mod").then((m) => (modCount = m.length)).catch(() => {});
  });
  const chip = $derived.by(() => {
    if (!sel) return "";
    const parts = [sel.loader === "vanilla" ? "Vanilla" : sel.client ? instanceKind(sel) : `${instanceKind(sel)} ${(sel.loaderVersion ?? "").split(".").slice(0, 2).join(".")}`.trim()];
    if (modCount !== null) parts.push(modCount === 1 ? t("1 mod") : t("{n} mods", { n: modCount }));
    else parts.push(sel.version);
    parts.push(`${Math.round((sel.ramMb ?? app.settings.ramMb) / 1024)} GB RAM`);
    return parts.join(" · ");
  });

  $effect(() => {
    const kind = featuredKind;
    const version = sel?.version ?? null;
    const loader = sel?.loader ?? null;
    api
      .search("modrinth", "", kind, kind === "mod" ? version : null, kind === "mod" ? loader : null, "downloads", 0)
      .then((r) => (featured = r.hits.slice(0, 3)))
      .catch(() => (featured = []));
  });
</script>

<section class="home">
  <!-- Destacado: 1160 × 280, radio 20, texto en (40, 40) -->
  <div class="hero">
    <HeroArt theme={app.settings.theme} animated={app.settings.animations} velo />
    <div class="text">
      <p class="eyebrow">{t(app.theme.eyebrow)}<FrogMark size={19} /></p>
      <h1>{app.theme.greeting(app.playerName)}</h1>
      {#if sel}
        <p class="sub">{t("Última partida:")} {sel.name} · {sel.version} {instanceKind(sel)} · {ago(sel.lastPlayed)}</p>
        <div class="gap"></div>
        <div class="actions">
          <PlayButton instance={sel} big />
          <button class="secondary" onclick={() => (app.view = "instances")}>{t("Mis instancias")}</button>
        </div>
      {:else}
        <p class="sub">{t("Crea tu primera instancia o instala un modpack para empezar.")}</p>
        <div class="gap"></div>
        <div class="actions">
          <button class="primary" onclick={() => (app.showNewInstance = true)}><Icon name="plus" size={18} /> {t("NUEVA INSTANCIA")}</button>
          <button class="secondary" onclick={() => app.browse("modpack", null)}>{t("Ver modpacks")}</button>
        </div>
      {/if}
    </div>
    {#if sel}
      <span class="chip">{chip}</span>
    {/if}
  </div>

  {#if row.length}
    <div class="head">
      <h2>{t("Tus instancias")}</h2>
      <button class="link" onclick={() => (app.view = "instances")}>{t("Ver todas")}</button>
    </div>
    <div class="row">
      {#each row as inst (inst.id)}
        <div
          class="inst"
          role="button"
          tabindex="0"
          onclick={() => (app.selectedId = inst.id)}
          ondblclick={() => app.openInstance(inst.id)}
          onkeydown={(e) => e.key === "Enter" && (app.selectedId = inst.id)}
        >
          <InstanceIcon name={inst.name} url={inst.iconUrl} data={inst.iconData} index={inst.accent} size={48} />
          <div class="info">
            <strong>{inst.name}</strong>
            <small>{inst.version} · {instanceKind(inst)}</small>
          </div>
          <PlayButton instance={inst} mini />
        </div>
      {/each}
    </div>
  {/if}

  {#if featured.length}
    <div class="head">
      <h2>{t("Descubrir en Modrinth")}</h2>
      <button class="link" onclick={() => app.browse(featuredKind, sel?.id ?? null, "", "modrinth")}>{t("Explorar todo")}</button>
    </div>
    <div class="row mods">
      {#each featured as hit, i (hit.project_id)}
        <button class="mod" onclick={() => app.browse(featuredKind, sel?.id ?? null, hit.title, "modrinth")}>
          <InstanceIcon name={hit.title} url={hit.icon_url} index={i + 1} size={56} />
          <div class="mod-info">
            <strong>{hit.title}</strong>
            <small>{t("por {author}", { author: hit.author })}</small>
            <p>{hit.description}</p>
            <span class="dl"><Icon name="download" size={12} /> {formatCount(hit.downloads)}</span>
          </div>
        </button>
      {/each}
    </div>
  {/if}
</section>

<style>
  .home {
    display: flex;
    flex-direction: column;
    gap: 20px;
  }

  /* ---------- Destacado ---------- */
  .hero {
    position: relative;
    height: 280px;
    flex-shrink: 0;
    border-radius: 20px;
    overflow: hidden;
  }
  .text {
    position: absolute;
    left: 40px;
    top: 40px;
    display: flex;
    flex-direction: column;
    gap: 8px;
  }
  /* "Sello · Rana tica" del Figma: 19×19, a 10 px del texto, centrado. */
  .eyebrow {
    display: flex;
    align-items: center;
    gap: 10px;
    height: 15px;
    margin: 0;
    font-size: 12px;
    line-height: 15px;
    font-weight: var(--eyebrow-weight);
    letter-spacing: 0.12em;
    color: var(--hero-eyebrow);
  }
  h1 {
    margin: 0;
    font-size: var(--greet-size);
    line-height: 1.2;
    font-weight: 800;
    letter-spacing: var(--greet-spacing);
    color: var(--hero-text);
  }
  .sub {
    margin: 0;
    font-size: 15px;
    line-height: 19px;
    color: var(--hero-muted);
  }
  .gap {
    height: 10px;
  }
  .actions {
    display: flex;
    gap: 10px;
  }
  .secondary {
    padding: 14px 20px;
    border-radius: 12px;
    font-size: 14px;
    line-height: 20px;
    font-weight: 600;
    color: var(--hero-text);
    background: rgba(255, 255, 255, 0.1);
    border: 1px solid var(--glass-stroke);
  }
  .secondary:hover {
    background: rgba(255, 255, 255, 0.16);
  }
  .primary {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 14px 28px 14px 26px;
    border-radius: 12px;
    font-size: 16px;
    line-height: 20px;
    font-weight: 800;
    letter-spacing: 0.06em;
    color: var(--play-ink);
    background: linear-gradient(135deg, var(--play-a), var(--play-b));
    box-shadow: var(--play-shadow);
  }
  .chip {
    position: absolute;
    right: 24px;
    top: var(--chip-top);
    bottom: var(--chip-bottom);
    padding: 6px 12px;
    border-radius: 999px;
    font-size: 12px;
    line-height: 15px;
    font-weight: var(--w-med);
    color: var(--chip-ink);
    background: var(--chip-bg);
  }

  /* ---------- Encabezados de sección ---------- */
  .head {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }
  h2 {
    margin: 0;
    font-size: 17px;
    line-height: 22px;
    font-weight: 700;
  }
  .link {
    color: var(--accent);
    font-size: 13px;
    font-weight: var(--strong-weight);
  }

  /* ---------- Tarjetas (4 y 3 columnas, separación 14) ---------- */
  /* A 1280×800 quedan 4 y 3 columnas como en el Figma; en ventanas más chicas se reacomodan. */
  .row {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(230px, 1fr));
    gap: 14px;
  }
  .row.mods {
    grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  }
  .inst,
  .mod {
    display: flex;
    gap: 12px;
    padding: 12px;
    text-align: left;
    border-radius: 14px;
    background: var(--surface);
    border: 1px solid var(--border);
    box-shadow: var(--card-shadow);
    cursor: pointer;
    transition: border-color 0.15s;
  }
  .inst {
    align-items: center;
  }
  .inst:hover,
  .mod:hover {
    border-color: var(--border-strong);
  }
  .info {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 2px;
  }
  .info strong {
    font-size: 14px;
    line-height: 18px;
    font-weight: 600;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .info small,
  .mod-info small {
    font-size: 12px;
    line-height: 15px;
    color: var(--muted);
  }
  .mod {
    align-items: flex-start;
    gap: 14px;
    padding: 14px;
  }
  .mod-info {
    min-width: 0;
    display: flex;
    flex-direction: column;
    align-items: flex-start;
    gap: 4px;
  }
  .mod-info strong {
    font-size: 15px;
    line-height: 19px;
    font-weight: 700;
  }
  .mod-info p {
    margin: 0;
    max-width: 250px;
    font-size: 12px;
    line-height: 15px;
    color: var(--muted);
    display: -webkit-box;
    -webkit-line-clamp: 2;
    line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
  }
  .dl {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    padding: 3px 8px;
    border-radius: 6px;
    font-size: 11px;
    line-height: 14px;
    font-weight: var(--w-med);
    color: var(--muted);
    background: var(--surface-2);
  }
</style>
