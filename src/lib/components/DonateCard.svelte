<script lang="ts">
  import { openUrl } from "@tauri-apps/plugin-opener";
  import { app } from "$lib/state.svelte";
  import { DONATE_URL, REPO_URL } from "$lib/links";
  import FrogMark from "./FrogMark.svelte";
  import Icon from "./Icon.svelte";
  import { t } from "$lib/i18n.svelte";

  function open(url: string) {
    openUrl(url).catch((e) => app.notify("error", t("No se pudo abrir el enlace: {e}", { e: String(e) })));
  }
</script>

<div class="donate card">
  <div class="logo"><FrogMark size={34} /></div>
  <div class="text">
    <strong>{t("Invita a comer al creador")} 🍽️</strong>
    <p>
      {t("TiquiLauncher es gratis y de código abierto, hecho en Costa Rica. Si te gusta, puedes invitarme a comer con una donación por PayPal: me ayuda a seguir agregando cosas nuevas. ¡Pura vida!")}
    </p>
  </div>
  <div class="actions">
    <button class="btn primary" onclick={() => open(DONATE_URL)}><Icon name="heart" size={15} /> {t("Donar con PayPal")}</button>
    <button class="btn sm" onclick={() => open(REPO_URL)}><Icon name="external" size={13} /> {t("Ver en GitHub")}</button>
  </div>
</div>

<style>
  .donate {
    display: flex;
    align-items: center;
    gap: 16px;
    padding: 18px;
    background:
      radial-gradient(120% 140% at 0% 0%, var(--accent-soft), transparent 60%),
      var(--surface);
  }
  .logo {
    width: 56px;
    height: 56px;
    flex-shrink: 0;
    display: grid;
    place-items: center;
    border-radius: 16px;
    background: linear-gradient(135deg, var(--logo-a), var(--logo-b));
  }
  .text {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 4px;
  }
  .text strong {
    font-size: 15px;
  }
  .text p {
    margin: 0;
    font-size: 13px;
    line-height: 1.5;
    color: var(--muted);
  }
  .actions {
    display: flex;
    flex-direction: column;
    align-items: stretch;
    gap: 6px;
  }
</style>
