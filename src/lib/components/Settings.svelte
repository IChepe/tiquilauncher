<script lang="ts">
  import { api } from "$lib/api";
  import { app } from "$lib/state.svelte";
  import { THEME_LIST } from "$lib/themes";
  import HeroArt from "./HeroArt.svelte";
  import Icon from "./Icon.svelte";
  import DonateCard from "./DonateCard.svelte";

  let ramGb = $state(Math.round(app.settings.ramMb / 1024));
  let javaPath = $state(app.settings.javaPath ?? "");
  let showSnapshots = $state(app.settings.showSnapshots);
  let saving = $state(false);

  async function save() {
    saving = true;
    const next = { ...app.settings, ramMb: ramGb * 1024, javaPath: javaPath.trim() || null, showSnapshots };
    try {
      await api.saveSettings(next);
      app.settings = next;
      app.notify("ok", "Ajustes guardados");
    } catch (e) {
      app.notify("error", String(e));
    } finally {
      saving = false;
    }
  }
</script>

<section class="settings">
  <h1 class="h1">Ajustes</h1>

  <div class="card group">
    <h2>Tema</h2>
    <div class="themes">
      {#each THEME_LIST as t (t.id)}
        <button class="theme" class:on={app.settings.theme === t.id} onclick={() => app.setTheme(t.id)}>
          <div class="thumb"><HeroArt theme={t.id} /></div>
          <div class="theme-info">
            <strong>{t.name}</strong>
            <small>{t.desc}</small>
          </div>
          {#if app.settings.theme === t.id}<span class="tick"><Icon name="check" size={14} /></span>{/if}
        </button>
      {/each}
    </div>
  </div>

  <div class="card group">
    <h2>Animaciones</h2>
    <div class="anim">
      <div class="who">
        <strong>Animaciones del banner</strong>
        <small>La rana parpadea y mira a los lados, la lava baja, el sol se esconde y la bandera ondea. Apágalas para ahorrar recursos.</small>
      </div>
      <button class="switch" class:on={app.settings.animations} role="switch" aria-checked={app.settings.animations} aria-label="Animaciones del banner" onclick={() => app.setAnimations(!app.settings.animations)}></button>
    </div>
    <div class="anim">
      <div class="who">
        <strong>Capas de TiquiLauncher en el juego</strong>
        <small>Instala el mod TiquiCapes en tus instancias Fabric y Quilt para ver las capas de los jugadores que usan TiquiLauncher.</small>
      </div>
      <button class="switch" class:on={app.settings.capes} role="switch" aria-checked={app.settings.capes} aria-label="Capas de TiquiLauncher" onclick={() => app.setCapes(!app.settings.capes)}></button>
    </div>
  </div>

  <div class="card group">
    <h2>Cuenta</h2>
    <div class="account">
      {#if app.account}
        <div class="avatar">{app.account.name.slice(0, 1).toUpperCase()}</div>
        <div class="who">
          <strong>{app.account.name}</strong>
          <small>Cuenta de Microsoft · Minecraft: Java Edition</small>
        </div>
        <button class="btn danger" onclick={() => app.logout()}><Icon name="logout" size={16} /> Cerrar sesión</button>
      {:else}
        <div class="avatar guest">?</div>
        <div class="who">
          <strong>Sin sesión</strong>
          <small>Para jugar necesitas una cuenta de Microsoft con Minecraft comprado.</small>
        </div>
        <button class="btn primary" onclick={() => (app.showLogin = true)}>Iniciar sesión con Microsoft</button>
      {/if}
    </div>
  </div>

  <div class="card group">
    <h2>Rendimiento</h2>
    <label class="field">
      <span>Memoria para el juego <b>{ramGb} GB</b></span>
      <input type="range" min="1" max="16" step="1" bind:value={ramGb} />
      <small class="muted">Para vanilla bastan 2–4 GB. Modpacks grandes: 6–8 GB.</small>
    </label>
  </div>

  <div class="card group">
    <h2>Java y versiones</h2>
    <label class="field">
      <span>Ruta de Java personalizada (opcional)</span>
      <input bind:value={javaPath} placeholder="Vacío = TiquiLauncher descarga el Java correcto" />
    </label>
    <label class="toggle">
      <input type="checkbox" bind:checked={showSnapshots} />
      <span>Mostrar snapshots al crear instancias</span>
    </label>
  </div>

  <DonateCard />

  <div class="save">
    <span class="version">
      <small class="muted">TiquiLauncher {app.info.version}</small>
      <button class="btn sm" onclick={() => app.checkUpdate(true)}><Icon name="refresh" size={13} /> Buscar actualizaciones</button>
    </span>
    <button class="btn primary" onclick={save} disabled={saving}>Guardar cambios</button>
  </div>
</section>

<style>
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
