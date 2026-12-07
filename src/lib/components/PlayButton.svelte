<script lang="ts">
  import { app } from "$lib/state.svelte";
  import type { Instance } from "$lib/api";
  import Icon from "./Icon.svelte";
  import { t } from "$lib/i18n.svelte";

  let { instance, big = false, mini = false }: { instance: Instance; big?: boolean; mini?: boolean } = $props();

  const busy = $derived(!!app.busy[instance.id]);
  const running = $derived(!!app.running[instance.id]);
  const progress = $derived(app.progress[instance.id]);
  /** Estilo Minecraft (Ajustes → Botón Jugar). */
  const mc = $derived(app.settings.playStyle === "minecraft");
  const pct = $derived(progress && progress.total > 0 ? Math.round((progress.current / progress.total) * 100) : null);

  function click(e: MouseEvent) {
    e.stopPropagation();
    if (running) app.stop(instance.id);
    else app.play(instance.id);
  }
</script>

{#if mini}
  <button class="mini" class:mc class:running title={running ? t("Detener") : app.account ? t("Jugar") : t("Inicia sesión con Microsoft para jugar")} disabled={busy} onclick={click}>
    {#if busy}<span class="spinner small"></span>{:else}<Icon name={running ? "stop" : "play"} size={14} />{/if}
  </button>
{:else if running}
  <button class="play running" class:mc class:big onclick={click}>
    <Icon name="stop" size={big ? 18 : 15} />
    <span>{t("Detener")}</span>
  </button>
{:else}
  <button class="play" class:mc class:big class:busy disabled={busy} onclick={click}>
    {#if busy}
      <span class="fill" style:width={pct !== null ? `${pct}%` : "100%"} class:indeterminate={pct === null}></span>
      <span class="label">
        <span>{progress?.stage ?? t("Preparando")}</span>
        {#if pct !== null}<span class="pct">{pct}%</span>{/if}
      </span>
    {:else if !app.account}
      <Icon name="logout" size={big ? 18 : 15} />
      <span>{big ? t("Inicia sesión para jugar") : t("Iniciar sesión")}</span>
    {:else}
      <Icon name="play" size={big ? 18 : 15} />
      <span class="word">{t("Jugar")}</span>
    {/if}
  </button>
{/if}

<style>
  .play {
    position: relative;
    overflow: hidden;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 10px;
    min-width: 112px;
    height: 40px;
    padding: 0 20px;
    border-radius: 12px;
    font-weight: 800;
    color: var(--play-ink);
    background: linear-gradient(135deg, var(--play-a), var(--play-b));
    box-shadow: var(--play-shadow);
    transition: transform 0.1s, filter 0.15s;
  }
  .play:hover:not(:disabled) {
    filter: brightness(1.07);
  }
  .play:active:not(:disabled) {
    transform: scale(0.97);
  }
  /* Botón JUGAR del Figma: padding 14 / 28 / 14 / 26, ícono 18, texto 16 ExtraBold con 6 % de espaciado. */
  .play.big {
    min-width: 0;
    height: auto;
    padding: 14px 28px 14px 26px;
    font-size: 16px;
    line-height: 20px;
  }
  .big .word {
    text-transform: uppercase;
    letter-spacing: 0.06em;
  }
  .play.busy {
    opacity: 1;
    min-width: 260px;
    cursor: progress;
    background: rgba(0, 0, 0, 0.35);
    color: #fff;
    box-shadow: none;
    border: 1px solid rgba(255, 255, 255, 0.15);
  }
  .fill {
    position: absolute;
    inset: 0 auto 0 0;
    background: linear-gradient(135deg, var(--accent), var(--accent-2));
    opacity: 0.45;
    transition: width 0.25s ease;
  }
  .fill.indeterminate {
    opacity: 1;
    background: linear-gradient(90deg, transparent, color-mix(in srgb, var(--accent) 45%, transparent), transparent);
    background-size: 50% 100%;
    background-repeat: no-repeat;
    animation: slide 1.2s linear infinite;
  }
  @keyframes slide {
    from { background-position: -100% 0; }
    to { background-position: 200% 0; }
  }
  .label {
    position: relative;
    display: flex;
    gap: 10px;
    font-size: 13px;
    font-weight: 600;
  }
  .pct {
    font-variant-numeric: tabular-nums;
    font-weight: 800;
  }
  .play.running {
    background: color-mix(in srgb, var(--danger) 16%, transparent);
    color: var(--danger);
    box-shadow: none;
    border: 1px solid color-mix(in srgb, var(--danger) 40%, transparent);
  }
  .mini {
    width: 34px;
    height: 34px;
    display: grid;
    place-items: center;
    border-radius: 10px;
    color: var(--accent);
    background: var(--nav-active);
    flex-shrink: 0;
    transition: transform 0.1s;
  }
  .mini:hover:not(:disabled) {
    transform: scale(1.06);
  }
  .mini.running {
    color: var(--danger);
    background: color-mix(in srgb, var(--danger) 14%, transparent);
  }
  .spinner.small {
    width: 14px;
    height: 14px;
  }
  /* ── Estilo Minecraft (mixto): colores del tema, letra pixelada Monocraft, bisel y borde
     de bloque, una textura suave encima y un "escalón" que se hunde al hacer clic. ── */
  .mc {
    --edge: color-mix(in srgb, var(--play-b) 50%, #000);
    --tex: url("/ui/mc-piedra.svg") 0 0 / 32px 32px;
    border-radius: 6px;
    border: 2px solid rgba(0, 0, 0, 0.55);
    font-family: "Monocraft", var(--mono);
    font-weight: 400;
    text-shadow: 2px 2px 0 color-mix(in srgb, var(--edge) 70%, transparent);
    background: var(--tex), linear-gradient(180deg, var(--play-a), var(--play-b));
    background-blend-mode: soft-light, normal;
    image-rendering: pixelated;
    box-shadow:
      inset 0 3px 0 rgba(255, 255, 255, 0.35),
      inset 0 -5px 0 rgba(0, 0, 0, 0.22),
      0 4px 0 var(--edge),
      0 8px 18px rgba(0, 0, 0, 0.3);
    transition: transform 0.08s, filter 0.15s, box-shadow 0.08s;
  }
  .mc:hover:not(:disabled) {
    filter: brightness(1.08);
    transform: translateY(-1px);
  }
  .mc:active:not(:disabled) {
    transform: translateY(4px);
    box-shadow:
      inset 0 3px 0 rgba(0, 0, 0, 0.2),
      inset 0 -2px 0 rgba(255, 255, 255, 0.15),
      0 0 0 var(--edge),
      0 2px 6px rgba(0, 0, 0, 0.3);
  }
  .play.mc {
    padding-bottom: 3px;
  }
  .play.mc.big {
    padding: 12px 32px 15px 28px;
    font-size: 18px;
    line-height: 20px;
  }
  .big.mc .word {
    letter-spacing: 0;
  }
  .play.mc.running,
  .mini.mc.running {
    --edge: #7a221b;
    color: #fff;
    border: 2px solid rgba(0, 0, 0, 0.55);
    background: var(--tex), linear-gradient(180deg, #ef6b5b, #c23b2f);
    background-blend-mode: soft-light, normal;
  }
  .play.mc.busy {
    color: #fff;
    background: var(--tex), rgba(0, 0, 0, 0.45);
    background-blend-mode: soft-light, normal;
    border: 2px solid rgba(0, 0, 0, 0.6);
    box-shadow: inset 0 3px 0 rgba(0, 0, 0, 0.25);
    transform: none;
  }
  .mc .fill {
    background: linear-gradient(180deg, var(--play-a), var(--play-b));
    opacity: 0.55;
  }
  .mc .label {
    font-weight: 400;
    font-size: 12px;
  }
  .mc .pct {
    font-weight: 400;
  }
  .mini.mc {
    color: var(--play-ink);
    border-radius: 6px;
  }
</style>
