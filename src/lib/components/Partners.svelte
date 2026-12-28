<script lang="ts">
  // Partners: streamers con cosméticos exclusivos que se reclaman mientras transmiten.
  // Quién está en vivo y quién puede reclamar lo decide el servidor (cloudflare/capes/src/campanas.js).
  import { openUrl } from "@tauri-apps/plugin-opener";
  import type { Partner } from "$lib/api";
  import { i18n, t } from "$lib/i18n.svelte";
  import Icon from "./Icon.svelte";

  export type Kind = "pet" | "hat" | "wings" | "cape";
  export type Exclusive = { kind: Kind; id: string };
  type Item = Exclusive & { name: string; img: string; label: string; frames?: number; layers?: number };

  let { partners, claims, viewing, worn, busy, onview, onwear, onclaim }: {
    partners: Partner[];
    /** "hat:id", "pet:id"… */
    claims: string[];
    viewing: Exclusive | null;
    /** Lo que lleva puesto, con el mismo formato que claims. */
    worn: string[];
    busy: boolean;
    onview: (item: Exclusive | null) => void;
    onwear: (item: Exclusive) => void;
    onclaim: (partner: Partner) => void;
  } = $props();

  const named = (x: { name: string; nameEn?: string }) => (i18n.lang === "en" && x.nameEn ? x.nameEn : t(x.name));
  const items = (p: Partner): Item[] => [
    ...p.pets.map((x) => ({ kind: "pet" as const, id: x.id, name: named(x), img: x.dataUrl, label: t("Mascota") })),
    ...p.hats.map((x) => ({ kind: "hat" as const, id: x.id, name: named(x), img: x.dataUrl, label: t("Sombrero") })),
    ...p.wings.map((x) => ({ kind: "wings" as const, id: x.id, name: named(x), img: x.dataUrl, label: t("Alas"), frames: x.frames, layers: x.layers })),
    ...p.capes.map((x) => ({ kind: "cape" as const, id: x.id, name: named(x), img: x.dataUrl, label: t("Capa") })),
  ];
  const has = (x: Exclusive) => claims.includes(`${x.kind}:${x.id}`);
  const same = (a: Exclusive | null, b: Exclusive) => a?.kind === b.kind && a.id === b.id;
  // Los regalos del staff solo los ve quien los tiene.
  const visible = $derived(partners.filter((p) => !p.staff || items(p).some(has)));
  const KINDS = { pet: "Mascota", hat: "Sombrero", wings: "Alas", cape: "Capa" };
  const channel = (p: Partner) => openUrl(`https://www.twitch.tv/${p.twitch}`).catch(() => {});
</script>

{#each visible as p (p.id)}
  {@const list = items(p)}
  {@const all = list.length > 0 && list.every(has)}
  {@const seen = list.find((x) => same(viewing, x)) ?? null}
  <div class="card partner" class:live={p.live} style:--p={p.color || "var(--accent)"}>
    <div class="head">
      <div class="who">
        <small>{p.staff ? t("Gracias por hacer TiquiLauncher") : t("Partner de TiquiLauncher")}</small>
        <h2>{p.staff ? t("Staff de TiquiLauncher") : p.name}</h2>
      </div>
      {#if p.live}<span class="badge" role="status"><i></i> {t("EN VIVO")}</span>{:else if p.soon}<span class="badge soon">{t("PRÓXIMAMENTE")}</span>{/if}
    </div>

    <p class="muted">
      {#if p.staff}
        {t("Exclusivo del equipo. Toca uno para verlo y ponértelo.")}
      {:else if p.soon}
        {t("Algo se está preparando… Se revelan cuando {name} los estrene en su directo, y ahí los podrás reclamar gratis.", { name: p.name })}
      {:else if all}
        {t("¡Son tuyos para siempre! Toca uno para verlo y ponértelo.")}
      {:else if p.live}
        {t("Reclama gratis sus cosméticos exclusivos mientras dure el directo. Te los quedas para siempre.")}
      {:else}
        {t("Sus cosméticos exclusivos se reclaman gratis cuando está en vivo. Mientras tanto, puedes verlos en 3D.")}
      {/if}
    </p>

    <div class="items">
      {#each p.soon ? (p.silhouettes ?? []) : [] as s, i (i)}
        <div class="item secret" style:--i={i}>
          <div class="img"><img src={s.dataUrl} alt="" width="84" height="84" /><b aria-hidden="true">?</b></div>
          <span>{t("Próximamente")}</span>
          <small>{t(KINDS[s.kind] ?? "")}</small>
        </div>
      {/each}
      {#each list as x (x.kind + x.id)}
        <button class="item" class:on={worn.includes(`${x.kind}:${x.id}`)} class:viewing={same(viewing, x)} disabled={busy} title={x.name} onclick={() => onview(same(viewing, x) ? null : x)}>
          <div class="img">
            {#if x.kind === "cape"}
              <div class="cape" style:background-image="url({x.img})"></div>
            {:else if x.kind === "wings"}
              <!-- Todas las capas de profundidad, una encima de otra -->
              <div class="wing">
                {#each { length: x.layers ?? 1 } as _, n (n)}
                  <div style:background-image="url({x.img})" style:background-size="{(x.layers ?? 1) * 100}% {(x.frames ?? 1) * 100}%" style:background-position="{(x.layers ?? 1) > 1 ? (n / ((x.layers ?? 1) - 1)) * 100 : 0}% 0"></div>
                {/each}
              </div>
            {:else}
              <img src={x.img} alt="" width="84" height="84" />
            {/if}
            {#if has(x)}<span class="mine" title={t("Es tuyo")}><Icon name="check" size={11} /></span>{/if}
          </div>
          <span>{x.name}</span>
          <small>{x.label}</small>
        </button>
      {/each}
    </div>

    <div class="actions">
      {#if seen && has(seen)}
        <button class="btn" disabled={busy} onclick={() => onview(null)}>{t("Cancelar")}</button>
        <button class="btn primary" disabled={busy || worn.includes(`${seen.kind}:${seen.id}`)} onclick={() => onwear(seen)}>
          {#if busy}<span class="spinner"></span>{:else}<Icon name="check" size={16} />{/if} {t("Ponerme {name}", { name: seen.name })}
        </button>
      {:else if !all && p.live}
        <button class="btn primary claim" disabled={busy} onclick={() => onclaim(p)}>
          {#if busy}<span class="spinner"></span>{:else}<Icon name="download" size={16} />{/if} {t("Reclamar gratis")}
        </button>
      {/if}
      {#if !p.staff}<button class="btn" onclick={() => channel(p)}>{p.live ? t("Ver directo") : t("Ver canal")}</button>{/if}
    </div>
    {#if !p.staff}<small class="note">{t("Colaboración con {name}. No hace falta seguir ni suscribirse.", { name: p.name })}</small>{/if}
  </div>
{/each}

<style>
  .partner {
    position: relative;
    display: flex;
    flex-direction: column;
    gap: 12px;
    padding: 18px;
    border: 1px solid color-mix(in srgb, var(--p) 45%, transparent);
    background:
      radial-gradient(120% 140% at 100% 0%, color-mix(in srgb, var(--p) 22%, transparent), transparent 60%),
      var(--surface);
  }
  .partner.live {
    border-color: var(--p);
    box-shadow: 0 0 22px color-mix(in srgb, var(--p) 30%, transparent);
  }
  .head {
    display: flex;
    align-items: center;
    gap: 12px;
  }
  .who {
    flex: 1;
    min-width: 0;
  }
  .who small {
    color: var(--muted);
    font-size: 12px;
  }
  h2 {
    margin: 0;
    font-size: 20px;
  }
  p {
    margin: 0;
    font-size: 13px;
  }
  .badge {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    padding: 5px 11px;
    border-radius: 999px;
    font-size: 12px;
    font-weight: 700;
    color: #fff;
    background: #d81f3c;
  }
  .badge i {
    width: 8px;
    height: 8px;
    border-radius: 50%;
    background: #fff;
    animation: late 1.4s ease-in-out infinite;
  }
  @keyframes late {
    50% {
      opacity: 0.25;
    }
  }
  .items {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
  }
  .item {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 3px;
    width: 116px;
    padding: 8px;
    border-radius: 12px;
    border: 1.5px solid transparent;
    background: var(--surface-2);
    font-size: 11px;
  }
  .badge.soon {
    color: var(--text);
    background: color-mix(in srgb, var(--p) 26%, transparent);
    border: 1px solid color-mix(in srgb, var(--p) 60%, transparent);
  }
  .secret {
    background: radial-gradient(circle at 50% 38%, color-mix(in srgb, var(--p) 34%, transparent), transparent 68%), var(--surface-2);
  }
  .secret img {
    filter: drop-shadow(0 0 5px color-mix(in srgb, var(--p) 80%, transparent));
    animation: respira 3.2s ease-in-out calc(var(--i) * 0.35s) infinite;
  }
  .secret b {
    position: absolute;
    right: 4px;
    top: 0;
    font-size: 17px;
    color: var(--p);
  }
  @keyframes respira {
    50% {
      transform: translateY(-3px);
    }
  }
  @media (prefers-reduced-motion: reduce) {
    .secret img {
      animation: none;
    }
  }
  .item.on {
    border-color: var(--p);
  }
  .item.viewing {
    border-color: var(--muted);
    border-style: dashed;
  }
  .item span,
  .item > small {
    max-width: 100%;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .item > small {
    color: var(--muted);
  }
  .img {
    position: relative;
    display: grid;
    place-items: center;
    width: 100%;
    height: 88px;
  }
  .cape {
    width: 50px;
    height: 80px;
    border-radius: 4px;
    image-rendering: pixelated;
    background-size: 320px 160px;
    background-position: -5px -5px;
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
  .item .mine {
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
  .actions {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }
  .note {
    font-size: 11px;
    color: var(--faint);
  }
</style>
