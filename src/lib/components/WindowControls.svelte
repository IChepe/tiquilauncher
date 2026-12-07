<script lang="ts">
  import { getCurrentWindow } from "@tauri-apps/api/window";
  import Icon from "./Icon.svelte";
  import { t } from "$lib/i18n.svelte";
  const win = getCurrentWindow();
</script>

<div class="controls">
  <button aria-label={t("Minimizar")} onclick={() => win.minimize()}><Icon name="min" size={14} /></button>
  <button aria-label={t("Maximizar")} onclick={() => win.toggleMaximize()}><Icon name="max" size={12} /></button>
  <button aria-label={t("Cerrar")} class="close" onclick={() => win.close()}><Icon name="x" size={14} /></button>
</div>

<style>
  .controls {
    display: flex;
    align-self: stretch;
  }
  button {
    width: 46px;
    display: grid;
    place-items: center;
    color: var(--muted);
    transition: background 0.12s, color 0.12s;
  }
  button:hover {
    background: var(--surface-2);
    color: var(--text);
  }
  .close:hover {
    background: #e81123;
    color: #fff;
  }
</style>
