<script lang="ts">
  import type { ThemeId } from "$lib/themes";
  // Banners pixel art del Figma ("Banner · Monteverde", "· Sarchí", "· Tricolor", "· Volcán Arenal").
  let { theme }: { theme: ThemeId } = $props();
</script>

<img class="art" src="/banners/{theme}.webp" alt="" draggable="false" />

<style>
  .art {
    position: absolute;
    inset: 0;
    width: 100%;
    height: 100%;
    /* Llena el espacio y recorta por la izquierda (el dibujo está a la derecha). */
    object-fit: cover;
    object-position: right center;
    pointer-events: none;
  }
</style>
