<script lang="ts">
  import { app } from "$lib/state.svelte";
  import Icon from "./Icon.svelte";

  const lines = $derived(app.selected ? (app.logs[app.selected.id] ?? []) : []);
  let box = $state<HTMLDivElement>();

  $effect(() => {
    lines.length;
    if (box) box.scrollTop = box.scrollHeight;
  });

  function level(line: string) {
    if (/ERROR|Exception|FATAL/.test(line)) return "err";
    if (/WARN/.test(line)) return "warn";
    return "";
  }
  import { t } from "$lib/i18n.svelte";
</script>

<div class="console">
  <header>
    <span><Icon name="terminal" size={15} /> {t("Consola")} {app.selected ? `· ${app.selected.name}` : ""}</span>
    <button class="btn icon" aria-label={t("Cerrar consola")} onclick={() => (app.consoleOpen = false)}><Icon name="x" size={14} /></button>
  </header>
  <div class="lines" bind:this={box}>
    {#each lines as line, i (i)}
      <div class={level(line)}>{line}</div>
    {:else}
      <div class="muted">{t("Aquí aparecerá lo que imprime el juego mientras se ejecuta.")}</div>
    {/each}
  </div>
</div>

<style>
  .console {
    height: 240px;
    display: flex;
    flex-direction: column;
    border-top: 1px solid var(--border);
    background: #07090c;
    flex-shrink: 0;
  }
  header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 6px 10px 6px 16px;
    border-bottom: 1px solid var(--border);
    color: var(--muted);
    font-size: 12px;
  }
  header span {
    display: flex;
    gap: 8px;
    align-items: center;
  }
  .lines {
    flex: 1;
    overflow: auto;
    padding: 10px 16px;
    font-family: var(--mono);
    font-size: 12px;
    line-height: 1.55;
    white-space: pre-wrap;
    word-break: break-all;
    user-select: text;
    color: #b6bfd0;
  }
  .err {
    color: var(--danger);
  }
  .warn {
    color: #fbbf24;
  }
</style>
