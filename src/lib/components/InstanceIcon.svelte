<script lang="ts">
  import { app } from "$lib/state.svelte";
  import { iconGradient } from "$lib/themes";

  let {
    name,
    index = 0,
    url = null,
    size = 48,
  }: { name: string; index?: number; url?: string | null; size?: number } = $props();
  let broken = $state(false);
</script>

{#if url && !broken}
  <img class="icon" src={url} alt="" style:width="{size}px" style:height="{size}px" style:border-radius="{size * 0.25}px" onerror={() => (broken = true)} />
{:else}
  <div
    class="icon block"
    style:width="{size}px"
    style:height="{size}px"
    style:border-radius="{size * 0.25}px"
    style:font-size="{size * 0.42}px"
    style:background={iconGradient(app.settings.theme, index)}
  >
    {name.trim().slice(0, 1).toUpperCase() || "?"}
  </div>
{/if}

<style>
  .icon {
    flex-shrink: 0;
    object-fit: cover;
    background: var(--surface-2);
  }
  .block {
    display: grid;
    place-items: center;
    color: rgba(255, 255, 255, 0.93);
    font-weight: 800;
    box-shadow: inset 0 -3px 0 rgba(0, 0, 0, 0.18), inset 0 2px 0 rgba(255, 255, 255, 0.2);
  }
</style>
