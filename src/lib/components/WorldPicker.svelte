<script lang="ts">
  import { onMount } from "svelte";
  import { app } from "$lib/state.svelte";
  import { api } from "$lib/api";
  import Modal from "./Modal.svelte";
  import { t } from "$lib/i18n.svelte";

  const pick = app.worldPicker!;
  const inst = app.instances.find((i) => i.id === pick.instance);
  let worlds = $state<string[] | null>(null);
  let world = $state("");

  onMount(async () => {
    try {
      worlds = await api.listWorlds(pick.instance);
      world = worlds[0] ?? "";
    } catch (e) {
      app.notify("error", String(e));
      worlds = [];
    }
  });

  function close() {
    app.worldPicker = null;
  }

  function confirm() {
    close();
    if (inst && world) app.install(pick.project, pick.title, "datapack", inst, world);
  }
</script>

<Modal title={t("¿En qué mundo instalar {title}?", { title: pick.title })} onclose={close}>
  {#if worlds === null}
    <span class="spinner"></span>
  {:else if !worlds.length}
    <p class="muted">
      {t("{name} todavía no tiene mundos. Los data packs se instalan dentro de un mundo: juega una vez, crea un mundo y vuelve.", { name: inst?.name ?? "" })}
    </p>
  {:else}
    <div class="worlds">
      {#each worlds as w}
        <label class="world" class:on={world === w}>
          <input type="radio" name="world" value={w} bind:group={world} />
          <span>{w}</span>
        </label>
      {/each}
    </div>
  {/if}
  {#snippet footer()}
    <button class="btn" onclick={close}>{t("Cancelar")}</button>
    <button class="btn primary" disabled={!world} onclick={confirm}>{t("Instalar")}</button>
  {/snippet}
</Modal>

<style>
  .worlds {
    display: flex;
    flex-direction: column;
    gap: 6px;
    max-height: 300px;
    overflow: auto;
  }
  .world {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 10px 12px;
    border-radius: 10px;
    background: var(--surface-2);
    border: 1px solid transparent;
    cursor: pointer;
  }
  .world.on {
    border-color: var(--accent);
  }
  .world input {
    accent-color: var(--accent);
  }
  p {
    margin: 0;
    line-height: 1.5;
  }
</style>
