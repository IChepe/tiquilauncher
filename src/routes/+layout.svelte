<script lang="ts">
  // Fuentes incluidas en la app (no se descargan de internet).
  import "@fontsource/outfit/400.css";
  import "@fontsource/outfit/500.css";
  import "@fontsource/bricolage-grotesque/500.css";
  import "@fontsource/plus-jakarta-sans/500.css";
  import "@fontsource/outfit/600.css";
  import "@fontsource/outfit/700.css";
  import "@fontsource/outfit/800.css";
  import "@fontsource/bricolage-grotesque/400.css";
  import "@fontsource/bricolage-grotesque/600.css";
  import "@fontsource/bricolage-grotesque/700.css";
  import "@fontsource/bricolage-grotesque/800.css";
  import "@fontsource/plus-jakarta-sans/400.css";
  import "@fontsource/plus-jakarta-sans/600.css";
  import "@fontsource/plus-jakarta-sans/700.css";
  import "@fontsource/plus-jakarta-sans/800.css";
  import "@fontsource/sora/400.css";
  import "@fontsource/sora/600.css";
  import "@fontsource/sora/700.css";
  import "@fontsource/sora/800.css";
  import "../app.css";
  let { children } = $props();
</script>

{@render children()}
