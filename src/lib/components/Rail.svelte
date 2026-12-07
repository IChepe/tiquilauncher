<script lang="ts">
  import { app, type View } from "$lib/state.svelte";
  import Icon, { type IconName } from "./Icon.svelte";
  import FrogMark from "./FrogMark.svelte";
  import { openUrl } from "@tauri-apps/plugin-opener";
  import { DONATE_URL } from "$lib/links";
  import { t } from "$lib/i18n.svelte";

  const items: { view: View; label: string; icon: IconName }[] = [
    { view: "home", label: "Inicio", icon: "home" },
    { view: "instances", label: "Instancias", icon: "grid" },
    { view: "explore", label: "Explorar", icon: "compass" },
    { view: "skins", label: "Skins", icon: "shirt" },
  ];
  let menu = $state(false);

  function isActive(v: View) {
    return app.view === v || (v === "instances" && app.view === "instance");
  }
</script>

<nav class="rail">
  <div class="logo" title="TiquiLauncher"><FrogMark size={28} /></div>
  <div class="gap"></div>
  {#each items as item (item.view)}
    <button class="nav" class:active={isActive(item.view)} title={t(item.label)} onclick={() => (app.view = item.view)}>
      <Icon name={item.icon} size={20} />
    </button>
  {/each}
  <button class="nav" title={t("Nueva instancia")} onclick={() => (app.showNewInstance = true)}>
    <Icon name="plus" size={20} />
  </button>

  <div class="spacer"></div>

  <button class="nav" class:active={app.view === "settings"} title={t("Ajustes")} onclick={() => (app.view = "settings")}>
    <Icon name="sliders" size={20} />
  </button>
  <div class="account-wrap">
    <button class="avatar" class:guest={!app.account} title={app.account ? app.account.name : t("Iniciar sesión")} onclick={() => (menu = !menu)}>
      {app.account ? app.account.name.slice(0, 1).toUpperCase() : "?"}
    </button>
    {#if menu}
      <div class="menu" role="menu">
        {#if app.account}
          <div class="who">
            <strong>{app.account.name}</strong>
            <small>{t("Cuenta de Microsoft · Premium")}</small>
          </div>
          <button onclick={() => { menu = false; app.view = "skins"; }}><Icon name="shirt" size={16} /> {t("Cambiar skin")}</button>
          <button onclick={() => { menu = false; openUrl(DONATE_URL); }}><Icon name="heart" size={16} /> {t("Invita a comer al creador")}</button>
          <button class="danger" onclick={() => { menu = false; app.logout(); }}><Icon name="logout" size={16} /> {t("Cerrar sesión")}</button>
        {:else}
          <div class="who">
            <strong>{t("Sin sesión")}</strong>
            <small>{t("Inicia sesión para poder jugar")}</small>
          </div>
          <button class="accent" onclick={() => { menu = false; app.showLogin = true; }}><Icon name="logout" size={16} /> {t("Iniciar sesión con Microsoft")}</button>
          <button onclick={() => { menu = false; openUrl(DONATE_URL); }}><Icon name="heart" size={16} /> {t("Invita a comer al creador")}</button>
        {/if}
      </div>
    {/if}
  </div>
</nav>

<svelte:window onclick={(e) => { if (menu && !(e.target as HTMLElement).closest(".account-wrap")) menu = false; }} />

<style>
  .rail {
    width: 64px;
    flex-shrink: 0;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 6px;
    padding: 14px 0;
    background: var(--rail);
    border-right: 1px solid var(--border);
  }
  .logo {
    width: 40px;
    height: 40px;
    border-radius: 12px;
    display: grid;
    place-items: center;
    font-weight: 800;
    font-size: 20px;
    line-height: 1;
    color: var(--logo-ink);
    background: linear-gradient(135deg, var(--logo-a), var(--logo-b));
  }
  .gap {
    height: 10px;
  }
  .spacer {
    flex: 1;
  }
  .nav {
    position: relative;
    width: 40px;
    height: 40px;
    display: grid;
    place-items: center;
    border-radius: 12px;
    color: var(--muted);
    transition: background 0.15s, color 0.15s;
  }
  .nav:hover {
    color: var(--text);
    background: var(--nav-active);
  }
  .nav.active {
    color: var(--accent);
    background: var(--nav-active);
  }
  .account-wrap {
    position: relative;
  }
  .avatar {
    width: 36px;
    height: 36px;
    border-radius: 10px;
    font-weight: 800;
    font-size: 16px;
    color: #fff;
    background: linear-gradient(135deg, var(--avatar-a), var(--avatar-b));
  }
  .avatar.guest {
    color: var(--muted);
    background: var(--surface-2);
    border: 1.5px dashed var(--border-strong);
  }
  .menu .accent {
    color: var(--accent);
  }
  .menu {
    position: absolute;
    left: 48px;
    bottom: 0;
    z-index: 40;
    width: 230px;
    padding: 6px;
    border-radius: 14px;
    background: var(--surface);
    border: 1px solid var(--border-strong);
    box-shadow: 0 20px 50px -15px rgba(0, 0, 0, 0.6);
    animation: pop 0.14s ease;
  }
  .who {
    display: flex;
    flex-direction: column;
    padding: 8px 10px 10px;
    border-bottom: 1px solid var(--border);
    margin-bottom: 4px;
  }
  .who small {
    color: var(--muted);
    font-size: 11px;
  }
  .menu button {
    width: 100%;
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 9px 10px;
    border-radius: 9px;
    text-align: left;
    font-size: 13px;
  }
  .menu button:hover {
    background: var(--surface-2);
  }
  .menu .danger:hover {
    color: var(--danger);
  }
  @keyframes pop {
    from { opacity: 0; transform: translateY(6px); }
  }
</style>
