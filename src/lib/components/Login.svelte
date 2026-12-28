<script lang="ts">
  import { openUrl } from "@tauri-apps/plugin-opener";
  import { app } from "$lib/state.svelte";
  import { api, type DeviceCode } from "$lib/api";
  import HeroArt from "./HeroArt.svelte";
  import Icon from "./Icon.svelte";
  import WindowControls from "./WindowControls.svelte";
  import FrogMark from "./FrogMark.svelte";
  import { t } from "$lib/i18n.svelte";

  let code = $state<DeviceCode | null>(null);
  let starting = $state(false);
  let copied = $state(false);
  let startError = $state<string | null>(null);

  const status = $derived(app.authStatus);
  const failed = $derived(status?.state === "error" ? status.message : startError);
  const steps = [
    { id: "waiting", label: "Cuenta de Microsoft" },
    { id: "xbox", label: "Xbox Live" },
    { id: "minecraft", label: "Minecraft y compra del juego" },
  ];
  const stepIndex = $derived(status ? Math.max(0, steps.findIndex((s) => s.id === status.state)) : 0);

  async function start() {
    starting = true;
    startError = null;
    app.authStatus = null;
    try {
      code = await api.loginStart();
      await copy();
      openUrl(code.verificationUri).catch(() => {});
    } catch (e) {
      startError = String(e);
      code = null;
    } finally {
      starting = false;
    }
  }

  async function copy() {
    if (!code) return;
    try {
      await navigator.clipboard.writeText(code.userCode);
      copied = true;
      setTimeout(() => (copied = false), 2000);
    } catch {
      /* el portapapeles puede no estar disponible */
    }
  }

  function cancel() {
    api.loginCancel();
    code = null;
    app.authStatus = null;
  }

  function close() {
    if (code) cancel();
    app.showLogin = false;
  }
</script>

<div class="login">
  <div class="bg"><HeroArt theme={app.settings.theme} animated={app.settings.animations} velo /></div>
  <div class="shade"></div>
  <header class="bar" data-tauri-drag-region>
    <span class="brand" data-tauri-drag-region><span class="logo"><FrogMark size={18} /></span> TiquiLauncher</span>
    <span class="drag" data-tauri-drag-region></span>
    <button class="back" onclick={close}><Icon name="back" size={16} /> {t("Volver al launcher")}</button>
    <WindowControls />
  </header>

  <div class="panel">
    <p class="eyebrow">{t(app.theme.eyebrow)}</p>
    <h1>{t("¡Pura vida!")}</h1>

    {#if !code || failed}
      <p class="lead">{t("Para jugar, inicia sesión con la cuenta de Microsoft que tiene")} <b>Minecraft: Java Edition</b>. {t("TiquiLauncher es premium: solo cuentas con el juego comprado pueden jugar.")}</p>
      {#if failed}
        <div class="error"><Icon name="x" size={16} /><span>{failed}</span></div>
      {/if}
      <button class="ms" disabled={starting} onclick={start}>
        <svg width="20" height="20" viewBox="0 0 21 21" aria-hidden="true">
          <rect x="1" y="1" width="9" height="9" fill="#f25022" /><rect x="11" y="1" width="9" height="9" fill="#7fba00" />
          <rect x="1" y="11" width="9" height="9" fill="#00a4ef" /><rect x="11" y="11" width="9" height="9" fill="#ffb900" />
        </svg>
        {starting ? t("Conectando…") : failed ? t("Intentar de nuevo") : t("Iniciar sesión con Microsoft")}
      </button>
      <p class="fine">{t("Nunca vemos tu contraseña: inicias sesión en la página oficial de Microsoft.")}</p>
    {:else}
      <ol class="how">
        <li>{t("Se abrió")} <b>{code.verificationUri.replace("https://", "")}</b> {t("en tu navegador.")}</li>
        <li>{t("Escribe este código (ya está copiado):")}</li>
      </ol>
      <button class="code" title={t("Copiar")} onclick={copy}>
        <span>{code.userCode}</span>
        <small><Icon name={copied ? "check" : "copy"} size={14} /> {copied ? t("Copiado") : t("Copiar")}</small>
      </button>
      <div class="row">
        <button class="btn" onclick={() => code && openUrl(code.verificationUri)}><Icon name="external" size={15} /> {t("Abrir página otra vez")}</button>
        <button class="btn" onclick={cancel}>{t("Cancelar")}</button>
      </div>
      <ul class="steps">
        {#each steps as s, i}
          <li class:done={i < stepIndex} class:current={i === stepIndex}>
            {#if i < stepIndex}<Icon name="check" size={14} />{:else if i === stepIndex}<span class="spinner"></span>{:else}<span class="dot"></span>{/if}
            {t(s.label)}
          </li>
        {/each}
      </ul>
    {/if}
  </div>
</div>

<style>
  .login {
    position: fixed;
    inset: 0;
    z-index: 60;
    animation: fade-in 0.2s ease;
    overflow: hidden;
    display: flex;
    flex-direction: column;
    background: var(--bg);
  }
  .bg {
    position: absolute;
    inset: 0;
  }
  .shade {
    position: absolute;
    inset: 0;
    background: linear-gradient(90deg, var(--bg) 0%, color-mix(in srgb, var(--bg) 70%, transparent) 45%, transparent 75%);
  }
  .bar {
    position: relative;
    height: 44px;
    display: flex;
    justify-content: space-between;
    align-items: stretch;
    padding-left: 16px;
  }
  @keyframes fade-in {
    from { opacity: 0; }
  }
  .drag {
    flex: 1;
  }
  .back {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 0 14px;
    font-size: 13px;
    font-weight: 600;
    color: var(--hero-text);
    opacity: 0.8;
  }
  .back:hover {
    opacity: 1;
  }
  .brand {
    display: flex;
    align-items: center;
    gap: 10px;
    font-weight: 700;
    color: var(--hero-text);
  }
  .logo {
    width: 26px;
    height: 26px;
    display: grid;
    place-items: center;
    border-radius: 8px;
    font-weight: 800;
    background: linear-gradient(135deg, var(--logo-a), var(--logo-b));
  }
  .panel {
    position: relative;
    margin: auto 0;
    margin-left: 8vw;
    width: 440px;
    display: flex;
    flex-direction: column;
    gap: 14px;
    padding: 34px;
    border-radius: 22px;
    background: color-mix(in srgb, var(--surface) 82%, transparent);
    border: 1px solid var(--border-strong);
    backdrop-filter: blur(16px);
    box-shadow: 0 40px 100px -30px rgba(0, 0, 0, 0.7);
    animation: rise 0.35s ease;
  }
  @keyframes rise {
    from { opacity: 0; transform: translateY(12px); }
  }
  .eyebrow {
    margin: 0;
    color: var(--accent);
    font-size: 12px;
    font-weight: 700;
    letter-spacing: 0.14em;
  }
  h1 {
    margin: -6px 0 0;
    font-size: 40px;
    font-weight: 800;
    letter-spacing: -0.03em;
  }
  .lead {
    margin: 0;
    color: var(--muted);
    line-height: 1.55;
  }
  .lead b {
    color: var(--text);
  }
  .ms {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 12px;
    height: 52px;
    margin-top: 6px;
    border-radius: 12px;
    font-weight: 700;
    font-size: 15px;
    color: var(--on-accent);
    background: linear-gradient(135deg, var(--accent), var(--accent-2));
    transition: filter 0.15s, transform 0.1s;
  }
  .ms:hover:not(:disabled) {
    filter: brightness(1.07);
  }
  .ms:active:not(:disabled) {
    transform: scale(0.98);
  }
  .ms svg {
    background: #fff;
    padding: 2px;
    border-radius: 4px;
  }
  .fine {
    margin: 0;
    font-size: 12px;
    color: var(--faint);
    text-align: center;
  }
  .error {
    display: flex;
    gap: 10px;
    align-items: flex-start;
    padding: 12px 14px;
    border-radius: 12px;
    font-size: 13px;
    line-height: 1.45;
    color: var(--text);
    background: color-mix(in srgb, var(--danger) 14%, transparent);
    border: 1px solid color-mix(in srgb, var(--danger) 35%, transparent);
    user-select: text;
  }
  .error :global(svg) {
    color: var(--danger);
    flex-shrink: 0;
    margin-top: 1px;
  }
  .how {
    margin: 0;
    padding-left: 20px;
    color: var(--muted);
    line-height: 1.7;
  }
  .how b {
    color: var(--text);
  }
  .code {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 16px 20px;
    border-radius: 14px;
    background: var(--surface-2);
    border: 1.5px dashed var(--accent);
  }
  .code span {
    font-family: var(--mono);
    font-size: 30px;
    font-weight: 700;
    letter-spacing: 0.18em;
    color: var(--accent);
    user-select: text;
  }
  .code small {
    display: flex;
    align-items: center;
    gap: 6px;
    color: var(--muted);
    font-size: 12px;
  }
  .row {
    display: flex;
    gap: 8px;
  }
  .steps {
    list-style: none;
    margin: 6px 0 0;
    padding: 14px 0 0;
    border-top: 1px solid var(--border);
    display: flex;
    flex-direction: column;
    gap: 10px;
  }
  .steps li {
    display: flex;
    align-items: center;
    gap: 10px;
    font-size: 13px;
    color: var(--faint);
  }
  .steps li.current {
    color: var(--text);
  }
  .steps li.done {
    color: var(--accent);
  }
  .steps .spinner {
    width: 14px;
    height: 14px;
  }
  .dot {
    width: 14px;
    height: 14px;
    border-radius: 50%;
    border: 2px solid var(--surface-3);
  }
</style>
