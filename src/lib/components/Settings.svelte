<script lang="ts">
  import { api, type PlayStyle } from "$lib/api";
  import { app } from "$lib/state.svelte";
  import { PAIS_LIST, TICO_LIST } from "$lib/themes";
  import HeroArt from "./HeroArt.svelte";
  import Icon from "./Icon.svelte";
  import DonateCard from "./DonateCard.svelte";
  import { LANGUAGES, t } from "$lib/i18n.svelte";

  const PLAY_STYLES: { id: PlayStyle; name: string; desc: string }[] = [
    { id: "tiqui", name: "TiquiLauncher", desc: "Redondeado, con los colores del tema" },
    { id: "minecraft", name: "Minecraft", desc: "Letra pixelada y botón de bloque que se hunde al hacer clic" },
  ];

  let ramGb = $state(Math.round(app.settings.ramMb / 1024));
  let javaPath = $state(app.settings.javaPath ?? "");
  let javaArgs = $state(app.settings.javaArgs ?? "");
  let showSnapshots = $state(app.settings.showSnapshots);
  let saving = $state(false);

  async function save() {
    saving = true;
    const next = { ...app.settings, ramMb: ramGb * 1024, javaPath: javaPath.trim() || null, javaArgs: javaArgs.trim(), showSnapshots };
    try {
      await api.saveSettings(next);
      app.settings = next;
      app.notify("ok", t("Ajustes guardados"));
    } catch (e) {
      app.notify("error", String(e));
    } finally {
      saving = false;
    }
  }
</script>

<section class="settings">
  <h1 class="h1">{t("Ajustes")}</h1>

  <div class="card group">
    <h2>{t("Idioma")}</h2>
    <div class="langs">
      <button class="btn" class:primary={app.settings.language === ""} onclick={() => app.setLanguage("")}>
        <Icon name="refresh" size={14} /> {t("Automático (sistema)")}
      </button>
      {#each LANGUAGES as l (l.id)}
        <button class="btn" class:primary={app.settings.language === l.id} onclick={() => app.setLanguage(l.id)}>
          <span class="code">{l.id}</span> {l.name}
        </button>
      {/each}
    </div>
  </div>

  <div class="card group">
    <h2>{t("Tema")}</h2>
    {#each [[t("Clásicos"), TICO_LIST], [t("Países de Latinoamérica"), PAIS_LIST]] as const as [title, list] (title)}
    <h3>{title}</h3>
    <div class="themes" class:tres={list.length > 4}>
      {#each list as th (th.id)}
        <button class="theme" class:on={app.settings.theme === th.id} onclick={() => app.setTheme(th.id)}>
          <div class="thumb"><HeroArt theme={th.id} /></div>
          <div class="theme-info">
            <strong>{t(th.name)}</strong>
            <small>{t(th.desc)}</small>
          </div>
          {#if app.settings.theme === th.id}<span class="tick"><Icon name="check" size={14} /></span>{/if}
        </button>
      {/each}
    </div>
    {/each}
  </div>

  <div class="card group">
    <h2>{t("Botón Jugar")}</h2>
    <div class="themes">
      {#each PLAY_STYLES as s (s.id)}
        <button class="theme" class:on={app.settings.playStyle === s.id} onclick={() => app.setPlayStyle(s.id)}>
          <div class="thumb sample">
            <span class="sample-btn {s.id}"><Icon name="play" size={16} />{t("JUGAR")}</span>
          </div>
          <div class="theme-info">
            <strong>{s.name}</strong>
            <small>{t(s.desc)}</small>
          </div>
          {#if app.settings.playStyle === s.id}<span class="tick"><Icon name="check" size={14} /></span>{/if}
        </button>
      {/each}
    </div>
  </div>

  <div class="card group">
    <h2>{t("Animaciones")}</h2>
    <div class="anim">
      <div class="who">
        <strong>{t("Animaciones del banner")}</strong>
        <small>{t("La rana parpadea y mira a los lados, la lava baja, el sol se esconde y la bandera ondea. Apágalas para ahorrar recursos.")}</small>
      </div>
      <button class="switch" class:on={app.settings.animations} role="switch" aria-checked={app.settings.animations} aria-label={t("Animaciones del banner")} onclick={() => app.setAnimations(!app.settings.animations)}></button>
    </div>
    <div class="anim">
      <div class="who">
        <strong>{t("Cosméticos de TiquiLauncher en el juego")}</strong>
        <small>{t("Instala el mod TiquiCapes en tus instancias con mods (Fabric, Quilt, NeoForge y Forge) para ver las capas, alas, sombreros y mascotas de los jugadores que usan TiquiLauncher. Las instancias de TiquiClient ya los traen.")}</small>
      </div>
      <button class="switch" class:on={app.settings.capes} role="switch" aria-checked={app.settings.capes} aria-label={t("Capas de TiquiLauncher")} onclick={() => app.setCapes(!app.settings.capes)}></button>
    </div>
  </div>

  <div class="card group">
    <h2>{t("Cuenta")}</h2>
    <div class="account">
      {#if app.account}
        <div class="avatar">{app.account.name.slice(0, 1).toUpperCase()}</div>
        <div class="who">
          <strong>{app.account.name}</strong>
          <small>{t("Cuenta de Microsoft · Minecraft: Java Edition")}</small>
        </div>
        <button class="btn danger" onclick={() => app.logout()}><Icon name="logout" size={16} /> {t("Cerrar sesión")}</button>
      {:else}
        <div class="avatar guest">?</div>
        <div class="who">
          <strong>{t("Sin sesión")}</strong>
          <small>{t("Para jugar necesitas una cuenta de Microsoft con Minecraft comprado.")}</small>
        </div>
        <button class="btn primary" onclick={() => (app.showLogin = true)}>{t("Iniciar sesión con Microsoft")}</button>
      {/if}
    </div>
  </div>

  <div class="card group">
    <h2>{t("Rendimiento")}</h2>
    <label class="field">
      <span>{t("Memoria para el juego")} <b>{ramGb} GB</b></span>
      <input type="range" min="1" max="16" step="1" bind:value={ramGb} />
      <small class="muted">{t("Para vanilla bastan 2–4 GB. Modpacks grandes: 6–8 GB.")}</small>
    </label>
  </div>

  <div class="card group">
    <h2>{t("Java y versiones")}</h2>
    <label class="field">
      <span>{t("Ruta de Java personalizada (opcional)")}</span>
      <input bind:value={javaPath} placeholder={t("Vacío = TiquiLauncher descarga el Java correcto")} />
    </label>
    <label class="field">
      <span>{t("Argumentos de Java (opcional)")}</span>
      <input bind:value={javaArgs} placeholder="-XX:+UseZGC" spellcheck="false" autocomplete="off" />
      <small class="muted">{t("Para usuarios avanzados. Mandan sobre los del launcher: si pones -Xmx, se usa esa memoria. Cada instancia puede tener los suyos.")}</small>
    </label>
    <label class="toggle">
      <input type="checkbox" bind:checked={showSnapshots} />
      <span>{t("Mostrar snapshots al crear instancias")}</span>
    </label>
  </div>

  <DonateCard />

  <div class="save">
    <span class="version">
      <small class="muted">TiquiLauncher {app.info.version}</small>
      <button class="btn sm" onclick={() => app.checkUpdate(true)}><Icon name="refresh" size={13} /> {t("Buscar actualizaciones")}</button>
    </span>
    <button class="btn primary" onclick={save} disabled={saving}>{t("Guardar cambios")}</button>
  </div>
</section>

<style>
  .langs {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
  }
  .code {
    font-size: 10px;
    font-weight: 800;
    letter-spacing: 0.06em;
    text-transform: uppercase;
    padding: 2px 5px;
    border-radius: 5px;
    border: 1px solid currentColor;
    opacity: 0.75;
  }
  .settings {
    max-width: 820px;
    display: flex;
    flex-direction: column;
    gap: 16px;
  }
  .group {
    display: flex;
    flex-direction: column;
    gap: 14px;
    padding: 18px;
  }
  h2 {
    margin: 0;
    font-size: 12px;
    text-transform: uppercase;
    letter-spacing: 0.08em;
    color: var(--muted);
  }
  .themes {
    display: grid;
    grid-template-columns: repeat(2, 1fr);
    gap: 12px;
  }
  .themes.tres {
    grid-template-columns: repeat(3, 1fr);
  }
  h3 {
    margin: 16px 0 10px;
    font-size: 13px;
    color: var(--muted);
  }
  h2 + h3 {
    margin-top: 0;
  }
  .theme {
    position: relative;
    display: flex;
    flex-direction: column;
    text-align: left;
    border-radius: 14px;
    overflow: hidden;
    background: var(--surface-2);
    border: 2px solid transparent;
    transition: border-color 0.15s, transform 0.15s;
  }
  .theme:hover {
    transform: translateY(-2px);
  }
  .theme.on {
    border-color: var(--accent);
  }
  .thumb {
    position: relative;
    height: 92px;
  }
  .sample {
    display: grid;
    place-items: center;
    background: var(--surface);
  }
  /* Muestras del botón Jugar (copian PlayButton.svelte, en pequeño). */
  .sample-btn {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    padding: 10px 22px;
    font-size: 14px;
  }
  .sample-btn.tiqui {
    border-radius: 12px;
    font-weight: 800;
    letter-spacing: 0.06em;
    color: var(--play-ink);
    background: linear-gradient(135deg, var(--play-a), var(--play-b));
    box-shadow: var(--play-shadow);
  }
  .sample-btn.minecraft {
    --edge: color-mix(in srgb, var(--play-b) 50%, #000);
    padding: 9px 26px 12px;
    border-radius: 6px;
    border: 2px solid rgba(0, 0, 0, 0.55);
    font-family: "Monocraft", var(--mono);
    color: var(--play-ink);
    text-shadow: 2px 2px 0 color-mix(in srgb, var(--edge) 70%, transparent);
    background: url("/ui/mc-piedra.svg") 0 0 / 32px 32px, linear-gradient(180deg, var(--play-a), var(--play-b));
    background-blend-mode: soft-light, normal;
    image-rendering: pixelated;
    box-shadow:
      inset 0 3px 0 rgba(255, 255, 255, 0.35),
      inset 0 -5px 0 rgba(0, 0, 0, 0.22),
      0 4px 0 var(--edge),
      0 8px 18px rgba(0, 0, 0, 0.3);
  }
  .theme-info {
    display: flex;
    flex-direction: column;
    gap: 2px;
    padding: 10px 12px 12px;
  }
  .theme-info small {
    color: var(--muted);
    font-size: 12px;
  }
  .tick {
    position: absolute;
    top: 8px;
    right: 8px;
    width: 24px;
    height: 24px;
    display: grid;
    place-items: center;
    border-radius: 50%;
    color: var(--on-accent);
    background: var(--accent);
  }
  .account {
    display: flex;
    align-items: center;
    gap: 12px;
  }
  .avatar {
    width: 44px;
    height: 44px;
    border-radius: 12px;
    display: grid;
    place-items: center;
    font-weight: 800;
    font-size: 18px;
    color: #fff;
    background: linear-gradient(135deg, var(--accent-2), var(--accent));
  }
  .avatar.guest {
    color: var(--muted);
    background: var(--surface-2);
    border: 1.5px dashed var(--border-strong);
  }
  .who {
    flex: 1;
    display: flex;
    flex-direction: column;
  }
  .who small {
    color: var(--muted);
    font-size: 12px;
  }
  .field {
    display: flex;
    flex-direction: column;
    gap: 8px;
  }
  .field > span {
    font-size: 13px;
    font-weight: 600;
    display: flex;
    justify-content: space-between;
  }
  .field b {
    color: var(--accent);
  }
  input[type="range"] {
    padding: 0;
    border: 0;
    background: transparent;
    accent-color: var(--accent);
  }
  small {
    font-size: 12px;
  }
  .toggle {
    display: flex;
    align-items: center;
    gap: 10px;
  }
  .toggle input {
    accent-color: var(--accent);
    width: 16px;
    height: 16px;
  }
  .anim {
    display: flex;
    align-items: center;
    gap: 16px;
  }
  .version {
    display: flex;
    align-items: center;
    gap: 10px;
  }
  .save {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding-bottom: 20px;
  }
</style>
