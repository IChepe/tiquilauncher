<script lang="ts">
  import { app } from "$lib/state.svelte";
  import { iconGradient } from "$lib/themes";

  let {
    name,
    index = 0,
    url = null,
    data = null,
    size = 48,
  }: { name: string; index?: number; url?: string | null; data?: string | null; size?: number } = $props();
  let broken = $state(false);
  // Radio como en el Figma: 48→12, 56→14 (un 25 %).
  const radius = $derived(Math.round(size * 0.25));
</script>

{#if data}
  <!-- Ícono elegido: bloque, objeto o cabeza de mob en pixel art, sobre un fondo suave -->
  <div class="icon chosen" style:width="{size}px" style:height="{size}px" style:border-radius="{radius}px">
    <img src={data} alt="" style:width="{Math.round(size * 0.72)}px" style:height="{Math.round(size * 0.72)}px" />
  </div>
{:else if url && !broken}
  <img class="icon" src={url} alt="" style:width="{size}px" style:height="{size}px" style:border-radius="{radius}px" onerror={() => (broken = true)} />
{:else}
  <div
    class="icon block"
    style:width="{size}px"
    style:height="{size}px"
    style:border-radius="{radius}px"
    style:font-size="{Math.round(size * 0.41)}px"
    style:background={iconGradient(app.settings.theme, index)}
  >
    <span>{name.trim().slice(0, 1).toUpperCase() || "?"}</span>
  </div>
{/if}

<style>
  .icon {
    flex-shrink: 0;
    object-fit: cover;
    background: var(--surface-2);
  }
  .chosen {
    display: grid;
    place-items: center;
    background: var(--surface-3);
    box-shadow: inset 0 0 0 1px var(--border);
  }
  .chosen img {
    image-rendering: pixelated;
  }
  .block {
    display: grid;
    place-items: center;
    font-weight: 800;
    line-height: 1;
  }
  .block span {
    color: #fff;
    opacity: var(--icon-opacity);
  }
</style>
