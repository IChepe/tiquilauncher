<script lang="ts">
  // Memoria y Java de una sola instancia. Lo que no se personaliza usa los ajustes generales.
  import { api, type Instance } from "$lib/api";
  import { app } from "$lib/state.svelte";
  import { t } from "$lib/i18n.svelte";
  import Modal from "./Modal.svelte";

  let { instance, onclose }: { instance: Instance; onclose: () => void } = $props();

  // svelte-ignore state_referenced_locally
  const start = { ...instance };
  const generalGb = Math.round(app.settings.ramMb / 1024);
  let ownRam = $state(start.ramMb != null);
  let ramGb = $state(Math.round((start.ramMb ?? app.settings.ramMb) / 1024));
  let ownArgs = $state(start.javaArgs != null);
  let args = $state(start.javaArgs ?? app.settings.javaArgs ?? "");
  let ownPath = $state(start.javaPath != null);
  let path = $state(start.javaPath ?? app.settings.javaPath ?? "");
  let saving = $state(false);
  let error = $state<string | null>(null);

  async function save(e: SubmitEvent) {
    e.preventDefault();
    saving = true;
    error = null;
    try {
      const saved = await api.setInstanceJava(instance.id, ownRam ? ramGb * 1024 : null, ownPath ? path.trim() || null : null, ownArgs ? args.trim() : null);
      app.instances = app.instances.map((i) => (i.id === saved.id ? saved : i));
      app.notify("ok", app.running[instance.id] ? t("Guardado. Se aplica la próxima vez que abras el juego.") : t("Ajustes de la instancia guardados"));
      onclose();
    } catch (err) {
      error = String(err);
    } finally {
      saving = false;
    }
  }
</script>

{#snippet own(label: string, general: string, on: boolean, set: (v: boolean) => void)}
  <div class="top">
    <div>
      <strong>{label}</strong>
      <small>{on ? t("Solo para esta instancia") : t("Usa los ajustes generales: {value}", { value: general })}</small>
    </div>
    <button type="button" class="switch" class:on role="switch" aria-checked={on} aria-label={t("Personalizar: {what}", { what: label })} onclick={() => set(!on)}></button>
  </div>
{/snippet}

<Modal title={t("Ajustes de {name}", { name: instance.name })} {onclose} width={500}>
  <form id="inst-java" onsubmit={save}>
    <section>
      {@render own(t("Memoria para el juego"), `${generalGb} GB`, ownRam, (v) => (ownRam = v))}
      {#if ownRam}
        <label class="ram"><input type="range" min="1" max="16" step="1" bind:value={ramGb} aria-label={t("Memoria para el juego")} /><b>{ramGb} GB</b></label>
        <small>{t("Para vanilla bastan 2–4 GB. Modpacks grandes: 6–8 GB.")}</small>
      {/if}
    </section>
    <section>
      {@render own(t("Argumentos de Java"), app.settings.javaArgs || t("ninguno"), ownArgs, (v) => (ownArgs = v))}
      {#if ownArgs}
        <input bind:value={args} placeholder="-XX:+UseZGC" spellcheck="false" autocomplete="off" aria-label={t("Argumentos de Java")} />
        <small>{t("Para usuarios avanzados. Mandan sobre los del launcher: si pones -Xmx, se usa esa memoria.")}</small>
      {/if}
    </section>
    <section>
      {@render own(t("Ruta de Java"), app.settings.javaPath || t("automático"), ownPath, (v) => (ownPath = v))}
      {#if ownPath}
        <input bind:value={path} placeholder={t("Vacío = TiquiLauncher descarga el Java correcto")} spellcheck="false" autocomplete="off" aria-label={t("Ruta de Java")} />
      {/if}
    </section>
    {#if error}<p class="error" role="alert">{error}</p>{/if}
  </form>
  {#snippet footer()}
    <button type="button" class="btn" onclick={onclose}>{t("Cancelar")}</button>
    <button type="submit" form="inst-java" class="btn primary" disabled={saving}>{saving ? t("Guardando…") : t("Guardar")}</button>
  {/snippet}
</Modal>

<style>
  form {
    display: flex;
    flex-direction: column;
    gap: 12px;
  }
  section {
    display: flex;
    flex-direction: column;
    gap: 9px;
    padding: 13px 14px;
    border-radius: 12px;
    background: var(--surface-2);
  }
  .top {
    display: flex;
    align-items: center;
    gap: 12px;
  }
  .top > div {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
    gap: 2px;
  }
  strong {
    font-size: 14px;
  }
  small {
    font-size: 12px;
    color: var(--muted);
    overflow-wrap: anywhere;
  }
  .ram {
    display: flex;
    align-items: center;
    gap: 12px;
  }
  .ram input {
    flex: 1;
    accent-color: var(--accent);
  }
  .ram b {
    min-width: 48px;
    text-align: right;
  }
  .error {
    margin: 0;
    font-size: 13px;
    color: var(--danger);
  }
</style>
