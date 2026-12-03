<script lang="ts">
  import { onMount } from "svelte";
  import { app } from "$lib/state.svelte";
  import Rail from "$lib/components/Rail.svelte";
  import Topbar from "$lib/components/Topbar.svelte";
  import Home from "$lib/components/Home.svelte";
  import Instances from "$lib/components/Instances.svelte";
  import InstanceDetail from "$lib/components/InstanceDetail.svelte";
  import Explore from "$lib/components/Explore.svelte";
  import Skins from "$lib/components/Skins.svelte";
  import Settings from "$lib/components/Settings.svelte";
  import Login from "$lib/components/Login.svelte";
  import Console from "$lib/components/Console.svelte";
  import NewInstanceModal from "$lib/components/NewInstanceModal.svelte";
  import WorldPicker from "$lib/components/WorldPicker.svelte";
  import Icon from "$lib/components/Icon.svelte";

  let ready = $state(false);

  onMount(async () => {
    try {
      await app.init();
    } catch (e) {
      app.notify("error", String(e));
    }
    ready = true;
  });
</script>

{#if !ready}
  <div class="splash"><span class="spinner"></span></div>
{:else}
  <div class="shell">
    <Rail />
    <div class="column">
      <Topbar />
      <main>
        {#key app.view}
          <div class="view">
            {#if app.view === "home"}<Home />
            {:else if app.view === "instances"}<Instances />
            {:else if app.view === "instance"}<InstanceDetail />
            {:else if app.view === "explore"}<Explore />
            {:else if app.view === "skins"}<Skins />
            {:else}<Settings />{/if}
          </div>
        {/key}
      </main>
      {#if app.consoleOpen}
        <Console />
      {:else}
        <button class="console-toggle" onclick={() => (app.consoleOpen = true)}>
          <Icon name="terminal" size={14} /> Consola
        </button>
      {/if}
    </div>
  </div>
{/if}

{#if app.showLogin}<Login />{/if}
{#if app.showNewInstance}<NewInstanceModal />{/if}
{#if app.worldPicker}<WorldPicker />{/if}

{#if app.toast}
  <div class="toast {app.toast.kind}" role="status">{app.toast.text}</div>
{/if}

<style>
  .splash {
    height: 100vh;
    display: grid;
    place-items: center;
  }
  .shell {
    height: 100vh;
    display: flex;
  }
  .column {
    position: relative;
    flex: 1;
    display: flex;
    flex-direction: column;
    min-width: 0;
  }
  main {
    flex: 1;
    overflow: auto;
    padding: 24px 28px 28px;
  }
  .view {
    animation: enter 0.22s ease;
  }
  @keyframes enter {
    from { opacity: 0; transform: translateY(6px); }
  }
  .console-toggle {
    position: absolute;
    right: 18px;
    bottom: 14px;
    display: flex;
    gap: 7px;
    align-items: center;
    padding: 7px 12px;
    border-radius: 999px;
    font-size: 12px;
    color: var(--muted);
    background: var(--surface-2);
    border: 1px solid var(--border);
    z-index: 5;
  }
  .console-toggle:hover {
    color: var(--text);
  }
  .toast {
    position: fixed;
    left: 50%;
    bottom: 22px;
    transform: translateX(-50%);
    max-width: 640px;
    padding: 11px 16px;
    border-radius: 12px;
    font-size: 13px;
    line-height: 1.45;
    z-index: 100;
    color: var(--text);
    background: var(--surface-3);
    border: 1px solid var(--border-strong);
    box-shadow: 0 16px 40px -12px rgba(0, 0, 0, 0.6);
    animation: up 0.2s ease;
    user-select: text;
  }
  .toast.error {
    border-color: color-mix(in srgb, var(--danger) 55%, transparent);
  }
  .toast.ok {
    border-color: color-mix(in srgb, var(--accent) 55%, transparent);
  }
  @keyframes up {
    from { opacity: 0; transform: translate(-50%, 8px); }
  }
</style>
