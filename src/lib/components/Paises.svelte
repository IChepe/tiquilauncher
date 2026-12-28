<script lang="ts">
  // International Update: cosméticos de cada país. Las piezas se descargan solo al abrir su país.
  import type { World } from "$lib/api";
  import type { Exclusive, Kind } from "./Partners.svelte";
  import { PAIS_CODES } from "$lib/paises";
  import { PAIS_LIST } from "$lib/themes";
  import { app } from "$lib/state.svelte";
  import { i18n, t } from "$lib/i18n.svelte";
  import Icon from "./Icon.svelte";

  type Item = Exclusive & { name: string; img: string; frames?: number; layers?: number };

  let { worlds, open, loading, error, viewing, worn, busy, onopen, onview, onwear }: {
    worlds: Record<string, World>;
    /** Código del país abierto ("mx"), o null. */
    open: string | null;
    loading: boolean;
    error: string | null;
    viewing: Exclusive | null;
    worn: string[];
    busy: boolean;
    onopen: (code: string | null) => void;
    onview: (item: Exclusive | null) => void;
    onwear: (item: Exclusive) => void;
  } = $props();

  const KINDS: [Kind, string][] = [["cape", "Capas"], ["wings", "Alas"], ["hat", "Sombreros"], ["pet", "Mascotas"]];
  let kind = $state<Kind>("cape");

  const named = (x: { name: string; nameEn?: string }) => (i18n.lang === "en" && x.nameEn ? x.nameEn : x.name);
  const world = $derived(open ? (worlds[open] ?? null) : null);
  const country = $derived(PAIS_LIST.find((p) => PAIS_CODES[p.id as keyof typeof PAIS_CODES] === open) ?? null);
  const items = $derived.by((): Item[] => {
    if (!world) return [];
    if (kind === "cape") return world.capes.map((x) => ({ kind, id: x.id, name: named(x), img: x.dataUrl }));
    if (kind === "wings") return world.wings.map((x) => ({ kind, id: x.id, name: named(x), img: x.dataUrl, frames: x.frames, layers: x.layers }));
    if (kind === "hat") return world.hats.map((x) => ({ kind, id: x.id, name: named(x), img: x.dataUrl }));
    return world.pets.map((x) => ({ kind, id: x.id, name: named(x), img: x.dataUrl }));
  });
  const same = (a: Exclusive | null, b: Exclusive) => a?.kind === b.kind && a.id === b.id;
  const seen = $derived(items.find((x) => same(viewing, x)) ?? null);
  const wearing = (x: Exclusive) => worn.includes(`${x.kind}:${x.id}`);
</script>

<div class="card block" style:--p={country?.vars.accent ?? "var(--accent)"}>
  <h2>{t("Países")} <span class="new">{t("International Update")}</span></h2>
  {#if !open}
    <p class="muted">{t("Capas animadas, alas, sombreros y mascotas de 21 países de Latinoamérica. Gratis para todos: elige un país para ver lo suyo.")}</p>
    <div class="grid">
      {#each PAIS_LIST as p (p.id)}
        {@const code = PAIS_CODES[p.id as keyof typeof PAIS_CODES]}
        <button class="country" class:has={worn.some((w) => w.split(":")[1].startsWith(code + "_"))} style:--p={p.vars.accent} onclick={() => onopen(code)}>
          <img src="/banners/{p.id}.webp" alt="" loading="lazy" draggable="false" />
          <span>{p.name}</span>
        </button>
      {/each}
    </div>
  {:else}
    <div class="top">
      {#if country}<img src="/banners/{country.id}.webp" alt="" draggable="false" />{/if}
      <button class="btn back" onclick={() => onopen(null)}><Icon name="back" size={15} /> {t("Todos los países")}</button>
      <strong>{country?.name}</strong>
      {#if country && app.settings.theme !== country.id}
        <button class="btn theme" onclick={() => country && app.setTheme(country.id)}>{t("Usar su tema")}</button>
      {/if}
    </div>
    <div class="tabs" role="tablist">
      {#each KINDS as [k, name] (k)}
        <button role="tab" aria-selected={kind === k} class:on={kind === k} onclick={() => (kind = k)}>{t(name)}</button>
      {/each}
    </div>
    {#if error}
      <div class="row">
        <span class="muted">{error}</span>
        <button class="btn" onclick={() => onopen(open)}><Icon name="refresh" size={16} /> {t("Reintentar")}</button>
      </div>
    {:else if loading || !world}
      <div class="row"><span class="spinner"></span></div>
    {:else}
      <div class="items">
        {#each items as x (x.kind + x.id)}
          <button class="item" class:on={wearing(x)} class:viewing={same(viewing, x)} disabled={busy} title={x.name} onclick={() => onview(same(viewing, x) ? null : x)}>
            <div class="img">
              {#if x.kind === "cape"}
                <div class="cape" style:background-image="url({x.img})"></div>
              {:else if x.kind === "wings"}
                <div class="wing">
                  {#each { length: x.layers ?? 1 } as _, n (n)}
                    <div style:background-image="url({x.img})" style:background-size="{(x.layers ?? 1) * 100}% {(x.frames ?? 1) * 100}%" style:background-position="{(x.layers ?? 1) > 1 ? (n / ((x.layers ?? 1) - 1)) * 100 : 0}% 0"></div>
                  {/each}
                </div>
              {:else}
                <img src={x.img} alt="" width="84" height="84" />
              {/if}
              {#if wearing(x)}<span class="mine"><Icon name="check" size={11} /></span>{/if}
            </div>
            <span>{x.name}</span>
          </button>
        {/each}
      </div>
      {#if seen}
        <div class="actions">
          <button class="btn" disabled={busy} onclick={() => onview(null)}>{t("Cancelar")}</button>
          <button class="btn primary" disabled={busy || wearing(seen)} onclick={() => onwear(seen)}>
            {#if busy}<span class="spinner"></span>{:else}<Icon name="check" size={16} />{/if} {t("Ponerme {name}", { name: seen.name })}
          </button>
        </div>
      {/if}
    {/if}
  {/if}
</div>

<style>
  .block {
    display: flex;
    flex-direction: column;
    gap: 12px;
    padding: 18px;
  }
  h2 {
    display: flex;
    align-items: center;
    gap: 10px;
    margin: 0;
    font-size: 16px;
  }
  .new {
    padding: 3px 9px;
    border-radius: 999px;
    font-size: 11px;
    font-weight: 700;
    color: var(--on-accent);
    background: linear-gradient(90deg, var(--accent), var(--accent-2));
  }
  p {
    margin: 0;
    font-size: 13px;
  }
  .grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
    gap: 10px;
  }
  .country {
    position: relative;
    height: 64px;
    overflow: hidden;
    border-radius: 12px;
    border: 2px solid transparent;
    background: var(--surface-2);
    transition: transform 0.15s, border-color 0.15s;
  }
  .country:hover {
    transform: translateY(-2px);
    border-color: var(--p);
  }
  .country.has {
    border-color: var(--p);
  }
  .country img,
  .top > img {
    position: absolute;
    inset: 0;
    width: 100%;
    height: 100%;
    object-fit: cover;
    object-position: 82% center;
  }
  .country span {
    position: absolute;
    left: 0;
    right: 0;
    bottom: 0;
    padding: 14px 10px 6px;
    text-align: left;
    font-size: 13px;
    font-weight: 700;
    color: #fff;
    text-shadow: 0 1px 3px rgba(0, 0, 0, 0.8);
    background: linear-gradient(transparent, rgba(0, 0, 0, 0.72));
  }
  .top {
    position: relative;
    display: flex;
    align-items: flex-end;
    gap: 10px;
    height: 120px;
    padding: 12px;
    overflow: hidden;
    border-radius: 14px;
  }
  .top::after {
    content: "";
    position: absolute;
    inset: 0;
    background: linear-gradient(transparent 30%, rgba(0, 0, 0, 0.65));
  }
  .top > :not(img) {
    position: relative;
    z-index: 1;
  }
  .top strong {
    flex: 1;
    font-size: 22px;
    color: #fff;
    text-shadow: 0 2px 6px rgba(0, 0, 0, 0.7);
  }
  .top .btn {
    color: #fff;
    background: rgba(0, 0, 0, 0.55);
    border-color: rgba(255, 255, 255, 0.25);
  }
  .top .back {
    position: absolute;
    left: 12px;
    top: 12px;
  }
  .tabs {
    display: flex;
    gap: 6px;
  }
  .tabs button {
    flex: 1;
    padding: 8px;
    border-radius: 10px;
    font-size: 13px;
    font-weight: 600;
    color: var(--muted);
    background: var(--surface-2);
  }
  .tabs .on {
    color: var(--text);
    background: color-mix(in srgb, var(--p) 26%, var(--surface-2));
    box-shadow: inset 0 0 0 1.5px var(--p);
  }
  .items {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(112px, 1fr));
    gap: 10px;
    max-height: 420px;
    overflow-y: auto;
  }
  .item {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 4px;
    min-width: 0;
    padding: 8px;
    border-radius: 12px;
    border: 1.5px solid transparent;
    background: var(--surface-2);
    font-size: 11px;
  }
  .item.on {
    border-color: var(--p);
  }
  .item.viewing {
    border-color: var(--p);
    border-style: dashed;
  }
  .item > span {
    max-width: 100%;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .img {
    position: relative;
    display: grid;
    place-items: center;
    width: 100%;
    height: 92px;
  }
  .cape {
    width: 55px;
    height: 88px;
    border-radius: 4px;
    image-rendering: pixelated;
    background-size: 352px 176px;
    background-position: -5.5px -5.5px;
  }
  .wing {
    position: relative;
    width: 84px;
    height: 84px;
  }
  .wing > div {
    position: absolute;
    inset: 0;
    image-rendering: pixelated;
    background-repeat: no-repeat;
  }
  .mine {
    position: absolute;
    right: 0;
    top: 0;
    display: grid;
    place-items: center;
    width: 19px;
    height: 19px;
    border-radius: 50%;
    color: #fff;
    background: #1f8f4e;
  }
  .actions,
  .row {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
  }
</style>
