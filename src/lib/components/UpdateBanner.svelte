<script lang="ts">
  import { app } from "$lib/state.svelte";
  import FrogMark from "./FrogMark.svelte";
  import Icon from "./Icon.svelte";
  import { i18n, t } from "$lib/i18n.svelte";

  const u = $derived(app.update!);
  // Solo las primeras líneas de las notas de la versión (en inglés, las de la sección "English").
  const notes = $derived.by(() => {
    let lines = u.notes.split("\n");
    const en = lines.findIndex((l) => /^#+\s*english/i.test(l.trim()));
    if (i18n.lang === "en" && en >= 0) lines = lines.slice(en + 1);
    return lines
      .map((l) => l.replace(/^[#>*\-\s]+/, "").trim())
      .filter((l) => l && !/^(español|english|descarga|download)/i.test(l))
      .slice(0, 3);
  });
</script>

<aside class="update" role="status">
  <div class="logo"><FrogMark size={26} /></div>
  <div class="body">
    <strong>{t("¡Hay una versión nueva!")} <span class="ver">{u.version}</span></strong>
    {#if u.status === "downloading"}
      <span class="muted">{t("Descargando")}{u.pct !== null ? ` ${u.pct}%` : "…"} — {t("el launcher se va a reiniciar solo.")}</span>
      <div class="bar"><div class="fill" class:indeterminate={u.pct === null} style:width="{u.pct ?? 100}%"></div></div>
    {:else}
      {#if notes.length}
        <ul>
          {#each notes as n}<li>{n}</li>{/each}
        </ul>
      {:else}
        <span class="muted">{t("Actualiza TiquiLauncher {from} → {to}.", { from: app.info.version, to: u.version })}</span>
      {/if}
      <div class="actions">
        <button class="btn primary sm" onclick={() => app.installUpdate()}>
          <Icon name="download" size={14} /> {u.status === "error" ? t("Reintentar") : t("Actualizar ahora")}
        </button>
        <button class="btn sm" onclick={() => (app.updateDismissed = true)}>{t("Más tarde")}</button>
      </div>
    {/if}
  </div>
</aside>

<style>
  .update {
    position: fixed;
    right: 20px;
    bottom: 20px;
    z-index: 70;
    width: 340px;
    display: flex;
    gap: 12px;
    padding: 14px;
    border-radius: 16px;
    background: var(--surface);
    border: 1px solid var(--border-strong);
    box-shadow: 0 20px 50px -15px rgba(0, 0, 0, 0.6);
    animation: rise 0.25s ease;
  }
  @keyframes rise {
    from { opacity: 0; transform: translateY(10px); }
  }
  .logo {
    width: 40px;
    height: 40px;
    flex-shrink: 0;
    display: grid;
    place-items: center;
    border-radius: 12px;
    background: linear-gradient(135deg, var(--logo-a), var(--logo-b));
  }
  .body {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 6px;
    font-size: 13px;
  }
  .ver {
    color: var(--accent);
  }
  ul {
    margin: 0;
    padding-left: 16px;
    color: var(--muted);
    font-size: 12px;
    line-height: 1.45;
  }
  .actions {
    display: flex;
    gap: 8px;
    margin-top: 2px;
  }
  .bar {
    height: 6px;
    border-radius: 99px;
    overflow: hidden;
    background: var(--surface-3);
  }
  .fill {
    height: 100%;
    border-radius: 99px;
    background: linear-gradient(90deg, var(--accent), var(--accent-2));
    transition: width 0.2s;
  }
  .fill.indeterminate {
    width: 40% !important;
    animation: slide 1.1s ease-in-out infinite;
  }
  @keyframes slide {
    from { transform: translateX(-100%); }
    to { transform: translateX(250%); }
  }
</style>
