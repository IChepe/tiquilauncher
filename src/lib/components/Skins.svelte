<script lang="ts">
  import { onMount } from "svelte";
  import { open } from "@tauri-apps/plugin-dialog";
  import { openUrl } from "@tauri-apps/plugin-opener";
  import { app } from "$lib/state.svelte";
  import { api, type LibrarySkin, type Partner, type SkinProfile, type TiquiCape, type PetCatalog, type PetItem, type TiquiHat, type TiquiWing, type World } from "$lib/api";
  import Icon from "./Icon.svelte";
  import Modal from "./Modal.svelte";
  import Paises from "./Paises.svelte";
  import Partners, { type Exclusive } from "./Partners.svelte";
  import SkinThumb from "./SkinThumb.svelte";
  import SkinViewer from "./SkinViewer.svelte";
  import { i18n, t } from "$lib/i18n.svelte";
  import { PAIS_CODES } from "$lib/paises";
  import { parsePet, petValue, type PetStyle } from "$lib/pets3d";

  let profile = $state<SkinProfile | null>(null);
  let library = $state<LibrarySkin[]>([]);
  let loading = $state(true);
  let working = $state(false);
  let error = $state<string | null>(null);

  // Skin nueva por aplicar: de un archivo del PC o de NameMC
  type Source = { kind: "file"; path: string } | { kind: "namemc"; reference: string };
  let upload = $state<{ source: Source; dataUrl: string; variant: "classic" | "slim"; name: string; save: boolean } | null>(null);

  let link = $state("");
  let fetching = $state(false);

  const activeCape = $derived(profile?.capes.find((c) => c.active) ?? null);

  // Partners: sus exclusivos no están en los catálogos, pero se ven en 3D igual que los demás
  let partners = $state<Partner[]>([]);
  let claims = $state<string[]>([]);
  let claiming = $state(false);
  let exclusive = $state<Exclusive | null>(null);
  // International Update: los países ya descargados (se piden al abrirlos)
  let worlds = $state<Record<string, World>>({});
  let openWorld = $state<string | null>(null);
  let worldLoading = $state(false);
  let worldError = $state<string | null>(null);
  const worldList = $derived(Object.values(worlds));

  async function loadWorld(code: string) {
    if (!worlds[code]) worlds = { ...worlds, [code]: await api.world(code) };
  }
  async function showWorld(code: string | null) {
    openWorld = code;
    worldError = null;
    if (!code) return;
    worldLoading = true;
    try {
      await loadWorld(code);
    } catch (e) {
      if (openWorld === code) worldError = String(e);
    } finally {
      if (openWorld === code) worldLoading = false;
    }
  }
  // Si llevas puesto algo de un país, se descarga para poder verlo en 3D.
  $effect(() => {
    for (const id of [myCape, myWings]) {
      const code = /^([a-z]{2})_/.exec(id ?? "")?.[1];
      if (code && (Object.values(PAIS_CODES) as string[]).includes(code)) loadWorld(code).catch(() => {});
    }
  });

  const exclusiveCapes = $derived([...partners.flatMap((p) => p.capes), ...worldList.flatMap((w) => w.capes)]);
  const exclusiveWings = $derived([...partners.flatMap((p) => p.wings), ...worldList.flatMap((w) => w.wings)]);
  const exclusivePets = $derived(partners.flatMap((p) => p.pets));
  // Deja de contar como "viendo" si después se elige otra cosa del catálogo.
  const viewing = $derived.by(() => {
    if (!exclusive) return null;
    const now = { cape: previewCape, wings: previewWings, hat: previewHat, pet: petDraft?.id ?? null }[exclusive.kind];
    return now === exclusive.id ? exclusive : null;
  });
  const worn = $derived.by(() => [myCape && `cape:${myCape}`, myWings && `wings:${myWings}`, myHat && `hat:${myHat}`, mine && `pet:${mine.id}`].filter((x) => typeof x === "string"));

  /** Si falla no se muestra nada: la sección es un extra y no debe estorbar al resto. */
  async function loadPartners() {
    try {
      const list = await api.partnersList();
      if (list.length) claims = await api.partnersClaims();
      partners = list;
    } catch {
      // se intenta otra vez en el próximo minuto
    }
  }

  function viewExclusive(x: Exclusive | null) {
    if (viewing?.kind === "cape") previewCape = null;
    if (viewing?.kind === "wings") previewWings = null;
    if (viewing?.kind === "hat") previewHat = null;
    if (viewing?.kind === "pet") petDraft = null;
    exclusive = x;
    if (x?.kind === "cape") previewCape = x.id;
    if (x?.kind === "wings") previewWings = x.id;
    if (x?.kind === "hat") previewHat = x.id;
    if (x?.kind === "pet") pickPet(x.id);
  }

  async function wearExclusive(x: Exclusive) {
    if (x.kind === "cape") await chooseCape(x.id);
    else if (x.kind === "wings") await chooseWings(x.id);
    else if (x.kind === "hat") await chooseHat(x.id);
    else if (petDraft && petCatalog) await choosePet(petValue(petDraft, petCatalog.colors));
  }

  async function claimFrom(p: Partner) {
    claiming = true;
    try {
      claims = [...new Set([...claims, ...(await api.partnersClaim(p.id))])];
      app.notify("ok", t("¡Los cosméticos de {name} ya son tuyos! Toca uno para ponértelo.", { name: p.name }));
    } catch (e) {
      app.notify("error", String(e));
      loadPartners(); // quizá acaba de terminar el directo
    } finally {
      claiming = false;
    }
  }

  // Capas de TiquiLauncher (servidor propio; en el juego las dibuja el mod TiquiCapes)
  let tiquiCapes = $state<TiquiCape[]>([]);
  let myCape = $state<string | null>(null);
  let capeVersions = $state<string[]>([]);
  let capeError = $state<string | null>(null);
  let capeSaving = $state(false);
  // Capa que se está viendo en 3D antes de ponérsela (null = la que uno tiene)
  let previewCape = $state<string | null>(null);
  const shownCape = $derived([...tiquiCapes, ...exclusiveCapes].find((c) => c.id === (previewCape ?? myCape)) ?? null);
  const previewing = $derived(tiquiCapes.find((c) => c.id === previewCape) ?? null);
  // Colecciones en el orden del catálogo
  const collections = $derived.by(() => {
    const groups = new Map<string, TiquiCape[]>();
    for (const c of tiquiCapes) {
      const key = c.collection || "TiquiLauncher";
      groups.set(key, [...(groups.get(key) ?? []), c]);
    }
    return [...groups];
  });

  // Fotogramas de la capa animada que se ve en 3D
  let strips = $state<Record<string, string>>({});
  const capeAnim = $derived.by(() => {
    const c = shownCape;
    if (!c || c.frames <= 1 || !strips[c.id]) return null;
    return { strip: strips[c.id], scale: c.scale, frames: c.frames, frameMs: c.frameMs };
  });
  $effect(() => {
    const c = shownCape;
    if (!c || c.frames <= 1 || c.id in strips) return;
    api.capesFrames(c.id).then((url) => (strips = { ...strips, [c.id]: url }), () => {});
  });

  async function loadCapes() {
    capeError = null;
    try {
      [tiquiCapes, myCape, capeVersions] = await Promise.all([api.capesCatalog(), api.capesCurrent(), api.capesVersions()]);
    } catch (e) {
      capeError = String(e);
    }
  }

  // Alas de TiquiLauncher: van aparte de la capa, se pueden usar las dos a la vez
  let tiquiWings = $state<TiquiWing[]>([]);
  let myWings = $state<string | null>(null);
  let wingsError = $state<string | null>(null);
  let wingsSaving = $state(false);
  let previewWings = $state<string | null>(null);
  const shownWings = $derived([...tiquiWings, ...exclusiveWings].find((w) => w.id === (previewWings ?? myWings)) ?? null);
  const previewingWings = $derived(tiquiWings.find((w) => w.id === previewWings) ?? null);
  /** background-position (en %) que muestra la capa de profundidad n de unas alas; fuera de rango, nada. */
  const layerPos = (w: TiquiWing, n: number) => (w.layers > 1 ? (n / (w.layers - 1)) * 100 : 500);
  const wingCollections = $derived.by(() => {
    const groups = new Map<string, TiquiWing[]>();
    for (const w of tiquiWings) {
      const key = w.collection || "TiquiLauncher";
      groups.set(key, [...(groups.get(key) ?? []), w]);
    }
    return [...groups];
  });

  async function loadWings() {
    wingsError = null;
    try {
      [tiquiWings, myWings] = await Promise.all([api.wingsCatalog(), api.wingsCurrent()]);
    } catch (e) {
      wingsError = String(e);
    }
  }

  async function chooseWings(id: string | null) {
    wingsSaving = true;
    try {
      myWings = await api.wingsSet(id);
      previewWings = null;
      app.notify("ok", id ? t("¡Alas puestas! Los jugadores con TiquiLauncher las verán.") : t("Alas quitadas."));
    } catch (e) {
      app.notify("error", String(e));
    } finally {
      wingsSaving = false;
    }
  }

  // Mascotas: se eligen y se personalizan aquí; la vista previa cambia al instante.
  let petCatalog = $state<PetCatalog | null>(null);
  let myPet = $state<string | null>(null);
  let petsError = $state<string | null>(null);
  let petSaving = $state(false);
  let petDraft = $state<PetStyle | null>(null);
  let petSearch = $state("");
  const petName = (p: PetItem) => (i18n.lang === "en" && p.nameEn ? p.nameEn : p.name);
  const mine = $derived(petCatalog ? parsePet(myPet, petCatalog.colors) : null);
  const shownPet = $derived(petDraft ?? mine);
  // Una exclusiva sin reclamar se puede ver, pero no personalizar.
  const petInfo = $derived([...(petCatalog?.pets ?? []), ...exclusivePets.filter((p) => claims.includes(`pet:${p.id}`)), ...worldList.flatMap((w) => w.pets)].find((p) => p.id === petDraft?.id) ?? null);
  const petChanged = $derived(petDraft !== null && petCatalog !== null && petValue(petDraft, petCatalog.colors) !== myPet);
  const petCollections = $derived.by(() => {
    const groups = new Map<string, PetItem[]>(), q = petSearch.trim().toLowerCase();
    for (const p of petCatalog?.pets ?? []) if (!q || `${p.name} ${p.nameEn} ${p.collection}`.toLowerCase().includes(q)) groups.set(p.collection, [...(groups.get(p.collection) ?? []), p]);
    return [...groups];
  });
  const PET_SIZES = [["chica", "Chica"], ["normal", "Normal"], ["grande", "Grande"]] as const;

  async function loadPets() {
    petsError = null;
    try {
      [petCatalog, myPet] = await Promise.all([api.petsCatalog(), api.petsCurrent()]);
    } catch (e) {
      petsError = String(e);
    }
  }

  /** Abre el editor con esta mascota, con el estilo que ya tenías. */
  function pickPet(id: string) {
    const from = petDraft ?? mine;
    petDraft = from ? { ...from, id } : { id, color: 0, acc: null, left: false, size: "normal" };
  }

  async function choosePet(value: string | null) {
    petSaving = true;
    try {
      myPet = await api.petsSet(value);
      petDraft = null;
      app.notify("ok", value ? t("¡Tu mascota ya va en tu hombro! La verán los jugadores que usan TiquiLauncher.") : t("Mascota guardada en casa."));
    } catch (e) {
      app.notify("error", String(e));
    } finally {
      petSaving = false;
    }
  }

  // Sombreros de TiquiLauncher (los dibujan TiquiClient y, en las demás instancias, el mod TiquiCapes)
  let tiquiHats = $state<TiquiHat[]>([]);
  let myHat = $state<string | null>(null);
  let hatsError = $state<string | null>(null);
  let hatSaving = $state(false);
  let previewHat = $state<string | null>(null);
  let hatVersions = $state<string[]>([]);
  const previewingHat = $derived(tiquiHats.find((h) => h.id === previewHat) ?? null);
  const hatName = (h: TiquiHat) => (i18n.lang === "en" && h.nameEn ? h.nameEn : h.name);
  const hatCollections = $derived.by(() => {
    const groups = new Map<string, TiquiHat[]>();
    for (const h of tiquiHats) groups.set(h.collection, [...(groups.get(h.collection) ?? []), h]);
    return [...groups];
  });

  async function loadHats() {
    hatsError = null;
    try {
      [tiquiHats, myHat, hatVersions] = await Promise.all([api.hatsCatalog(), api.hatsCurrent(), api.capesVersions()]);
    } catch (e) {
      hatsError = String(e);
    }
  }

  async function chooseHat(id: string | null) {
    hatSaving = true;
    try {
      myHat = await api.hatsSet(id);
      previewHat = null;
      app.notify("ok", id ? t("¡Sombrero puesto! Lo verán los jugadores que usan TiquiLauncher.") : t("Sombrero quitado."));
    } catch (e) {
      app.notify("error", String(e));
    } finally {
      hatSaving = false;
    }
  }

  async function chooseCape(id: string | null) {
    capeSaving = true;
    try {
      myCape = await api.capesSet(id);
      previewCape = null;
      app.notify("ok", id ? t("¡Capa puesta! Los jugadores con TiquiLauncher la verán.") : t("Capa de TiquiLauncher quitada."));
    } catch (e) {
      app.notify("error", String(e));
    } finally {
      capeSaving = false;
    }
  }

  async function load() {
    loading = true;
    error = null;
    try {
      [profile, library] = await Promise.all([api.skinProfile(), api.skinLibrary()]);
    } catch (e) {
      error = String(e);
    } finally {
      loading = false;
    }
  }

  onMount(() => {
    if (app.account) {
      load();
      loadCapes();
      loadWings();
      loadPets();
      loadHats();
      loadPartners();
      // Mientras esta pantalla está a la vista, avisa si un partner empieza o termina su directo.
      const reloj = setInterval(() => document.hidden || loadPartners(), 60_000);
      return () => clearInterval(reloj);
    }
    loading = false;
  });

  async function run(task: () => Promise<SkinProfile>, ok: string) {
    working = true;
    try {
      profile = await task();
      app.notify("ok", ok);
    } catch (e) {
      app.notify("error", String(e));
    } finally {
      working = false;
    }
  }

  async function pickFile() {
    const path = await open({ multiple: false, filters: [{ name: t("Skin de Minecraft"), extensions: ["png"] }] });
    if (typeof path !== "string") return;
    try {
      const dataUrl = await api.skinReadFile(path);
      const file = path.split(/[\\/]/).pop()?.replace(/\.png$/i, "") ?? t("Mi skin");
      upload = { source: { kind: "file", path }, dataUrl, variant: await guessVariant(dataUrl), name: file, save: true };
    } catch (e) {
      app.notify("error", String(e));
    }
  }

  /** Las skins "delgadas" (Alex) dejan transparente la columna 54 del brazo derecho. */
  async function guessVariant(dataUrl: string): Promise<"classic" | "slim"> {
    const img = new Image();
    img.src = dataUrl;
    await img.decode();
    if (img.height !== 64) return "classic";
    const c = document.createElement("canvas");
    c.width = c.height = 64;
    const ctx = c.getContext("2d")!;
    ctx.drawImage(img, 0, 0);
    const a = ctx.getImageData(54, 20, 2, 12).data;
    for (let i = 3; i < a.length; i += 4) if (a[i] !== 0) return "classic";
    return "slim";
  }

  /** Abre la vista previa de una skin de NameMC (enlace pegado, nombre o elegida en la ventana). */
  async function fromNamemc(input: string) {
    fetching = true;
    try {
      const sk = await api.namemcPreview(input);
      upload = {
        source: { kind: "namemc", reference: sk.reference },
        dataUrl: sk.dataUrl,
        variant: sk.variant ?? (await guessVariant(sk.dataUrl)),
        name: sk.label,
        save: true,
      };
      link = "";
    } catch (e) {
      app.notify("error", String(e));
    } finally {
      fetching = false;
    }
  }

  // Cuando se elige una skin en la ventana de NameMC.
  $effect(() => {
    const pick = app.namemcPick;
    if (pick && profile && !fetching) {
      app.namemcPick = null;
      fromNamemc(pick);
    }
  });

  async function openNamemc() {
    try {
      await api.namemcOpen();
    } catch (e) {
      app.notify("error", String(e));
    }
  }

  async function applyUpload() {
    if (!upload) return;
    const u = upload;
    upload = null;
    const saveAs = u.save ? u.name : null;
    const src = u.source;
    await run(
      () => (src.kind === "file" ? api.skinUpload(src.path, u.variant, saveAs) : api.namemcApply(src.reference, u.variant, saveAs)),
      t("¡Skin cambiada! Se verá en tu próxima partida."),
    );
    if (u.save) library = await api.skinLibrary();
  }

  async function removeFromLibrary(id: string) {
    try {
      await api.skinLibraryDelete(id);
      library = library.filter((s) => s.id !== id);
    } catch (e) {
      app.notify("error", String(e));
    }
  }
</script>

{#if !app.account}
  <div class="card empty">
    <Icon name="shirt" size={34} />
    <strong>{t("Inicia sesión para cambiar tu skin")}</strong>
    <span>{t("Las skins y capas son de tu cuenta de Minecraft.")}</span>
    <button class="btn primary" onclick={() => (app.showLogin = true)}>{t("Iniciar sesión con Microsoft")}</button>
  </div>
{:else if loading}
  <div class="empty"><span class="spinner"></span></div>
{:else if error}
  <div class="card empty">
    <strong>{t("No se pudo cargar tu perfil")}</strong>
    <span>{error}</span>
    <button class="btn" onclick={load}><Icon name="refresh" size={16} /> {t("Reintentar")}</button>
  </div>
{:else if profile}
  <section class="skins">
    <div class="stage card">
      <div class="glow" aria-hidden="true"></div>
      <SkinViewer skin={profile.skin?.dataUrl ?? null} cape={shownCape?.dataUrl ?? activeCape?.dataUrl ?? null} {capeAnim} wings={shownWings} hat={previewHat ?? myHat} pet={shownPet} model={profile.skin?.variant ?? "classic"} width={320} height={440} />
      <div class="nameplate">
        <strong>{profile.name}</strong>
        <small>{profile.skin?.variant === "slim" ? t("Modelo delgado (Alex)") : t("Modelo clásico (Steve)")}</small>
      </div>
    </div>

    <div class="side">
      <Partners
        {partners}
        {claims}
        {viewing}
        {worn}
        busy={claiming || capeSaving || wingsSaving || hatSaving || petSaving}
        onview={viewExclusive}
        onwear={wearExclusive}
        onclaim={claimFrom}
      />
      <Paises
        {worlds}
        open={openWorld}
        loading={worldLoading}
        error={worldError}
        {viewing}
        {worn}
        busy={capeSaving || wingsSaving || hatSaving || petSaving}
        onopen={showWorld}
        onview={viewExclusive}
        onwear={wearExclusive}
      />
      <div class="card block">
        <h2>{t("Tu skin")}</h2>
        <p class="muted">{t("Sube un PNG de 64×64 desde tu PC.")}</p>
        <div class="row">
          <button class="btn primary" disabled={working} onclick={pickFile}><Icon name="upload" size={16} /> {t("Subir skin…")}</button>
          <button class="btn" disabled={working} onclick={() => run(api.skinReset, t("Skin restablecida."))}><Icon name="refresh" size={16} /> {t("Restablecer")}</button>
          {#if working}<span class="spinner"></span>{/if}
        </div>
      </div>

      <div class="card block">
        <h2>{t("Skins de NameMC")}</h2>
        <p class="muted">
          {t("Explora skins en NameMC y toca")} <b>{t("Usar esta skin en TiquiLauncher")}</b>. {t("También puedes pegar aquí el enlace de una skin o el nombre de un jugador para copiar su skin.")}
        </p>
        <div class="row">
          <button class="btn primary" onclick={openNamemc}><Icon name="compass" size={16} /> {t("Explorar NameMC")}</button>
        </div>
        <form class="row link" onsubmit={(e) => { e.preventDefault(); if (link.trim()) fromNamemc(link); }}>
          <input bind:value={link} placeholder={t("Enlace de NameMC o nombre de jugador")} spellcheck="false" disabled={fetching} />
          <button class="btn" type="submit" disabled={fetching || !link.trim()}>
            {#if fetching}<span class="spinner"></span>{:else}<Icon name="download" size={16} />{/if} {t("Ver skin")}
          </button>
        </form>
        <small class="credit">{t("Skins de la comunidad de")} <button class="linkish" onclick={() => openUrl("https://namemc.com").catch(() => {})}>NameMC</button>. {t("TiquiLauncher no está afiliado a NameMC.")}</small>
      </div>

      <div class="card block">
        <h2>{t("Capas oficiales")}</h2>
        {#if !profile.capes.length}
          <p class="muted">{t("Tu cuenta no tiene capas. Se consiguen en eventos de Minecraft (como el Minecraft Live).")}</p>
        {:else}
          <div class="capes">
            <button class="cape" class:on={!activeCape} disabled={working} onclick={() => run(() => api.capeSet(null), t("Capa oculta."))}>
              <div class="cape-img none"><Icon name="x" size={18} /></div>
              <span>{t("Sin capa")}</span>
            </button>
            {#each profile.capes as c (c.id)}
              <button class="cape" class:on={c.active} disabled={working} onclick={() => run(() => api.capeSet(c.id), t("Capa \"{name}\" puesta.", { name: c.alias }))}>
                <div class="cape-img" style:background-image="url({c.dataUrl})"></div>
                <span>{c.alias}</span>
              </button>
            {/each}
          </div>
        {/if}
      </div>

      <div class="card block hats">
        <h2>{t("Mascotas")} <span class="new pets">{t("Pet Update")}</span></h2>
        <p class="muted">
          {t("150 mascotas que van en tu hombro: respiran, parpadean y miran a su alrededor. Elige una y personalízala. Las ven los jugadores que usan TiquiLauncher, con TiquiClient o con Fabric, Quilt, Forge y NeoForge.")}
          {t("Gratis para todos.")}
        </p>
        {#if petsError}
          <div class="row">
            <span class="muted">{t("No se pudieron cargar las mascotas.")}</span>
            <button class="btn" onclick={loadPets}><Icon name="refresh" size={16} /> {t("Reintentar")}</button>
          </div>
        {:else if !petCatalog}
          <div class="row"><span class="spinner"></span></div>
        {:else}
          {#if petDraft && petInfo}
            <div class="pet-editor">
              <div class="pet-head">
                <img src={petInfo.dataUrl} alt="" width="64" height="64" />
                <div><strong>{petName(petInfo)}</strong><small>{t(petInfo.collection)}</small></div>
                <button class="btn" disabled={petSaving} onclick={() => (petDraft = null)}>{t("Cancelar")}</button>
                <button class="btn primary" disabled={petSaving || !petChanged} onclick={() => petDraft && petCatalog && choosePet(petValue(petDraft, petCatalog.colors))}>
                  {#if petSaving}<span class="spinner"></span>{:else}<Icon name="check" size={16} />{/if} {t("Llevarla")}
                </button>
              </div>
              <div class="pet-row">
                <span>{t("Color")}</span>
                <div class="swatches">
                  {#each petCatalog.colors as c, i (c.id)}
                    <button class="swatch" class:on={petDraft.color === i} class:rainbow={c.muestra === "arcoiris"} style:--c={c.muestra} title={petName(c)} aria-label={petName(c)} onclick={() => petDraft && (petDraft.color = i)}></button>
                  {/each}
                </div>
              </div>
              <div class="pet-row">
                <span>{t("Accesorio")}</span>
                <div class="accs">
                  <button class="acc" class:on={!petDraft.acc} title={t("Sin accesorio")} aria-label={t("Sin accesorio")} onclick={() => petDraft && (petDraft.acc = null)}><Icon name="x" size={16} /></button>
                  {#each petCatalog.accessories as a (a.id)}
                    <button class="acc" class:on={petDraft.acc === a.id} title={petName(a)} aria-label={petName(a)} onclick={() => petDraft && (petDraft.acc = a.id)}><img src={a.dataUrl} alt="" width="40" height="40" /></button>
                  {/each}
                </div>
              </div>
              <div class="pet-row two">
                <span>{t("Hombro")}</span>
                <div class="seg">
                  <button class:on={!petDraft.left} onclick={() => petDraft && (petDraft.left = false)}>{t("Derecho")}</button>
                  <button class:on={petDraft.left} onclick={() => petDraft && (petDraft.left = true)}>{t("Izquierdo")}</button>
                </div>
                <span>{t("Tamaño")}</span>
                <div class="seg">
                  {#each PET_SIZES as [id, name] (id)}
                    <button class:on={petDraft.size === id} onclick={() => petDraft && (petDraft.size = id)}>{t(name)}</button>
                  {/each}
                </div>
              </div>
            </div>
          {/if}
          <input class="pet-search" bind:value={petSearch} placeholder={t("Buscar mascota…")} spellcheck="false" />
          <div class="capes">
            <button class="cape" class:on={!myPet} disabled={petSaving} onclick={() => { petDraft = null; if (myPet) choosePet(null); }}>
              <div class="cape-img none"><Icon name="x" size={18} /></div>
              <span>{t("Ninguna")}</span>
            </button>
          </div>
          {#each petCollections as [name, list] (name)}
            <h3 class="collection">{t(name)} <small>{list.length}</small></h3>
            <div class="capes">
              {#each list as p (p.id)}
                <button class="cape hat" class:on={mine?.id === p.id} class:viewing={petDraft?.id === p.id} title={petName(p)} disabled={petSaving} onclick={() => pickPet(p.id)}>
                  <img src={p.dataUrl} alt="" width="96" height="96" loading="lazy" />
                  <span>{petName(p)}</span>
                </button>
              {/each}
            </div>
          {:else}
            <p class="muted">{t("Ninguna mascota se llama así.")}</p>
          {/each}
        {/if}
      </div>

      <div class="card block hats">
        <h2>{t("Sombreros")} <span class="new xmas">{t("Navidad Update")}</span></h2>
        <p class="muted">
          {t("50 sombreros navideños en 3D: se mueven, brillan y parpadean. Los ven los jugadores que usan TiquiLauncher, con TiquiClient o con Fabric, Quilt, Forge y NeoForge")}
          {#if hatVersions.length}({hatVersions.join(", ")}){/if}. {t("Gratis para todos.")}
        </p>
        {#if hatsError}
          <div class="row">
            <span class="muted">{t("No se pudieron cargar los sombreros.")}</span>
            <button class="btn" onclick={loadHats}><Icon name="refresh" size={16} /> {t("Reintentar")}</button>
          </div>
        {:else if !tiquiHats.length}
          <div class="row"><span class="spinner"></span></div>
        {:else}
          {#if previewingHat}
            <div class="preview-bar">
              <div>
                <strong>{hatName(previewingHat)}</strong>
                <small>{t(previewingHat.collection)}</small>
              </div>
              <button class="btn" disabled={hatSaving} onclick={() => (previewHat = null)}>{t("Cancelar")}</button>
              <button class="btn primary" disabled={hatSaving} onclick={() => chooseHat(previewingHat.id)}>
                {#if hatSaving}<span class="spinner"></span>{:else}<Icon name="check" size={16} />{/if} {t("Ponérmelo")}
              </button>
            </div>
          {/if}
          <div class="capes">
            <button class="cape" class:on={!myHat} disabled={hatSaving} onclick={() => { previewHat = null; if (myHat) chooseHat(null); }}>
              <div class="cape-img none"><Icon name="x" size={18} /></div>
              <span>{t("Ninguno")}</span>
            </button>
          </div>
          {#each hatCollections as [name, list] (name)}
            <h3 class="collection">{t(name)} <small>{list.length}</small></h3>
            <div class="capes">
              {#each list as h (h.id)}
                <button
                  class="cape hat"
                  class:on={myHat === h.id}
                  class:viewing={previewHat === h.id}
                  title={hatName(h)}
                  disabled={hatSaving}
                  onclick={() => (previewHat = h.id === myHat ? null : h.id)}
                >
                  <img src={h.dataUrl} alt="" width="96" height="96" />
                  <span>{hatName(h)}</span>
                </button>
              {/each}
            </div>
          {/each}
        {/if}
      </div>

      <div class="card block">
        <h2>{t("Capas de TiquiLauncher")}</h2>
        <p class="muted">
          {t("Gratis para todos. Las ven los jugadores que usan TiquiLauncher en instancias Fabric, Quilt, NeoForge o Forge")}
          {#if capeVersions.length}({capeVersions.join(", ")}){/if}. {t("Si eliges una, se muestra en lugar de tu capa oficial.")}
        </p>
        {#if capeError}
          <div class="row">
            <span class="muted">{t("No se pudieron cargar las capas.")}</span>
            <button class="btn" onclick={loadCapes}><Icon name="refresh" size={16} /> {t("Reintentar")}</button>
          </div>
        {:else if !tiquiCapes.length}
          <div class="row"><span class="spinner"></span></div>
        {:else}
          <p class="muted small">{t("Toca una capa para verla en 3D; las animadas se mueven.")}</p>
          {#if previewing}
            <div class="preview-bar">
              <div>
                <strong>{previewing.name}</strong>
                <small>{[previewing.collection, previewing.series].filter(Boolean).join(" · ")}</small>
              </div>
              <button class="btn" disabled={capeSaving} onclick={() => (previewCape = null)}>{t("Cancelar")}</button>
              <button class="btn primary" disabled={capeSaving} onclick={() => chooseCape(previewing.id)}>
                {#if capeSaving}<span class="spinner"></span>{:else}<Icon name="check" size={16} />{/if} {t("Ponérmela")}
              </button>
            </div>
          {/if}
          <div class="capes">
            <button class="cape" class:on={!myCape} disabled={capeSaving} onclick={() => { previewCape = null; if (myCape) chooseCape(null); }}>
              <div class="cape-img none"><Icon name="x" size={18} /></div>
              <span>{t("Ninguna")}</span>
            </button>
          </div>
          {#each collections as [name, list] (name)}
            <h3 class="collection">{name} <small>{list.length}</small></h3>
            <div class="capes">
              {#each list as c (c.id)}
                <button
                  class="cape"
                  class:on={myCape === c.id}
                  class:viewing={previewCape === c.id}
                  title={[c.name, c.series].filter(Boolean).join(" · ")}
                  disabled={capeSaving}
                  onclick={() => (previewCape = c.id === myCape ? null : c.id)}
                >
                  <div class="cape-img" style:background-image="url({c.dataUrl})">
                    {#if c.frames > 1}<span class="anim" title={t("Animada")}>▶</span>{/if}
                  </div>
                  <span>{c.name}</span>
                </button>
              {/each}
            </div>
          {/each}
        {/if}
      </div>

      <div class="card block">
        <h2>{t("Alas de TiquiLauncher")} <span class="new">{t("Nuevo")}</span></h2>
        <p class="muted">
          {t("Alas animadas a juego con cada capa: aletean cuando caminas, saltas o vuelas, y se pliegan al agacharte. Se usan junto con tu capa. Gratis para todos.")}
        </p>
        {#if wingsError}
          <div class="row">
            <span class="muted">{t("No se pudieron cargar las alas.")}</span>
            <button class="btn" onclick={loadWings}><Icon name="refresh" size={16} /> {t("Reintentar")}</button>
          </div>
        {:else if !tiquiWings.length}
          <div class="row"><span class="spinner"></span></div>
        {:else}
          {#if previewingWings}
            <div class="preview-bar">
              <div>
                <strong>{previewingWings.name}</strong>
                <small>{[previewingWings.collection, previewingWings.series].filter(Boolean).join(" · ")}</small>
              </div>
              <button class="btn" disabled={wingsSaving} onclick={() => (previewWings = null)}>{t("Cancelar")}</button>
              <button class="btn primary" disabled={wingsSaving} onclick={() => chooseWings(previewingWings.id)}>
                {#if wingsSaving}<span class="spinner"></span>{:else}<Icon name="check" size={16} />{/if} {t("Ponérmelas")}
              </button>
            </div>
          {/if}
          <div class="capes">
            <button class="cape" class:on={!myWings} disabled={wingsSaving} onclick={() => { previewWings = null; if (myWings) chooseWings(null); }}>
              <div class="cape-img none"><Icon name="x" size={18} /></div>
              <span>{t("Ninguna")}</span>
            </button>
          </div>
          {#each wingCollections as [name, list] (name)}
            <h3 class="collection">{name} <small>{list.length}</small></h3>
            <div class="capes">
              {#each list as w (w.id)}
                <button
                  class="cape wing"
                  class:on={myWings === w.id}
                  class:viewing={previewWings === w.id}
                  title={[t(w.name), w.series].filter(Boolean).join(" · ")}
                  disabled={wingsSaving}
                  onclick={() => (previewWings = w.id === myWings ? null : w.id)}
                >
                  <div
                    class="wing-img"
                    style:--img="url({w.dataUrl})"
                    style:--frames={w.frames}
                    style:--layers={w.layers}
                    style:--p1="{layerPos(w, 1)}%"
                    style:--p2="{layerPos(w, 2)}%"
                    style:--p3="{layerPos(w, 3)}%"
                  >
                    <i></i><i></i>
                    {#if w.frames > 1}<span class="anim" title={t("Animada")}>▶</span>{/if}
                  </div>
                  <span>{t(w.name)}</span>
                </button>
              {/each}
            </div>
          {/each}
        {/if}
      </div>

      <div class="card block">
        <h2>{t("Mi biblioteca")}</h2>
        {#if !library.length}
          <p class="muted">{t("Las skins que subas se guardan aquí para cambiar entre ellas con un clic.")}</p>
        {:else}
          <div class="library">
            {#each library as s (s.id)}
              <div class="lib-item">
                <button class="lib-thumb" title={t("Usar {name}", { name: s.name })} disabled={working} onclick={() => run(() => api.skinUseLibrary(s.id), t("Ahora usas \"{name}\".", { name: s.name }))}>
                  <SkinThumb src={s.dataUrl} size={72} />
                </button>
                <span title={s.name}>{s.name}</span>
                <button class="del" title={t("Quitar de la biblioteca")} onclick={() => removeFromLibrary(s.id)}><Icon name="x" size={12} /></button>
              </div>
            {/each}
          </div>
        {/if}
      </div>
    </div>
  </section>
{/if}

{#if upload}
  <Modal title={t("Nueva skin")} onclose={() => (upload = null)} width={560}>
    <div class="upload">
      <div class="preview">
        <SkinViewer skin={upload.dataUrl} model={upload.variant} width={200} height={280} />
      </div>
      <div class="upload-form">
        <div class="field">
          <span>{t("Modelo de brazos")}</span>
          <div class="tabs">
            <button class:active={upload.variant === "classic"} onclick={() => upload && (upload.variant = "classic")}>{t("Clásico (Steve)")}</button>
            <button class:active={upload.variant === "slim"} onclick={() => upload && (upload.variant = "slim")}>{t("Delgado (Alex)")}</button>
          </div>
        </div>
        <label class="check">
          <input type="checkbox" bind:checked={upload.save} />
          <span>{t("Guardar en mi biblioteca")}</span>
        </label>
        {#if upload.save}
          <label class="field">
            <span>{t("Nombre")}</span>
            <input bind:value={upload.name} maxlength="32" />
          </label>
        {/if}
      </div>
    </div>
    {#snippet footer()}
      <button class="btn" onclick={() => (upload = null)}>{t("Cancelar")}</button>
      <button class="btn primary" onclick={applyUpload}>{t("Aplicar skin")}</button>
    {/snippet}
  </Modal>
{/if}

<style>
  .skins {
    display: grid;
    grid-template-columns: 360px 1fr;
    gap: 18px;
    align-items: start;
  }
  .stage {
    /* Se queda a la vista mientras se recorren los catálogos. */
    position: sticky;
    top: 0;
    overflow: hidden;
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 18px 0 20px;
  }
  .glow {
    position: absolute;
    width: 300px;
    height: 300px;
    top: 60px;
    border-radius: 50%;
    background: radial-gradient(circle, var(--accent-soft), transparent 70%);
    filter: blur(10px);
  }
  .stage :global(canvas) {
    position: relative;
  }
  .nameplate {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 2px;
  }
  .nameplate strong {
    font-size: 18px;
  }
  .nameplate small {
    color: var(--muted);
    font-size: 12px;
  }
  .side {
    display: flex;
    flex-direction: column;
    gap: 14px;
  }
  .block {
    padding: 18px;
    display: flex;
    flex-direction: column;
    gap: 10px;
  }
  h2 {
    margin: 0;
    font-size: 16px;
  }
  .block p {
    margin: 0;
    font-size: 13px;
  }
  .row {
    display: flex;
    gap: 8px;
    align-items: center;
  }
  .capes {
    display: flex;
    gap: 10px;
    flex-wrap: wrap;
  }
  .link input {
    flex: 1;
    min-width: 0;
  }
  .credit {
    font-size: 11px;
    color: var(--faint);
  }
  .credit .linkish {
    font: inherit;
    padding: 0;
    color: inherit;
    text-decoration: underline;
  }
  .cape {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 6px;
    width: 84px;
    padding: 8px;
    border-radius: 12px;
    border: 1.5px solid transparent;
    background: var(--surface-2);
    font-size: 11px;
  }
  .cape.on {
    border-color: var(--accent);
  }
  .cape.viewing {
    border-color: var(--muted);
    border-style: dashed;
  }
  .collection {
    margin: 14px 0 8px;
    font-size: 13px;
    font-weight: 600;
  }
  .collection small {
    color: var(--faint);
    font-weight: 400;
  }
  .small {
    font-size: 12px;
  }
  .preview-bar {
    position: sticky;
    top: 0;
    z-index: 2;
    display: flex;
    align-items: center;
    gap: 8px;
    margin: 8px 0 12px;
    padding: 10px 12px;
    border-radius: 12px;
    background: var(--surface-3);
  }
  .preview-bar > div {
    flex: 1;
    min-width: 0;
    display: flex;
    flex-direction: column;
  }
  .preview-bar small {
    color: var(--muted);
  }
  .cape span {
    max-width: 100%;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  /* La capa frontal ocupa (1,1)-(11,17) de una textura de 64×32: se recorta con background. */
  .cape-img {
    position: relative;
    width: 40px;
    height: 64px;
    border-radius: 4px;
    image-rendering: pixelated;
    background-size: 256px 128px;
    background-position: -4px -4px;
  }
  .anim {
    position: absolute;
    right: -4px;
    bottom: -4px;
    display: grid;
    place-items: center;
    width: 16px;
    height: 16px;
    border-radius: 50%;
    font-size: 8px;
    color: #fff;
    background: var(--accent);
  }
  /* Alas: el primer fotograma del ala con sus capas de profundidad una encima de otra (la textura
     las trae una al lado de la otra), y su espejo al lado. */
  .cape.wing {
    width: 112px;
  }
  .wing-img {
    position: relative;
    display: flex;
    width: 96px;
    height: 48px;
    margin: 8px 0;
  }
  .wing-img i {
    flex: 1;
    image-rendering: pixelated;
    background-image: var(--img), var(--img), var(--img), var(--img);
    background-size: calc(var(--layers) * 100%) calc(var(--frames) * 100%);
    background-position: var(--p3) 0, var(--p2) 0, var(--p1) 0, 0 0;
    background-repeat: no-repeat;
  }
  .wing-img i:first-child {
    transform: scaleX(-1);
  }
  .cape.hat {
    width: 112px;
  }
  .new.pets {
    color: #fff;
    background: linear-gradient(90deg, #ff7a3c, #e84f9a);
  }
  .pet-editor {
    position: sticky;
    top: 8px;
    z-index: 4;
    display: flex;
    flex-direction: column;
    gap: 12px;
    padding: 14px;
    margin: 12px 0;
    border-radius: 14px;
    background: var(--surface-2);
    border: 1px solid var(--accent);
  }
  .pet-head,
  .pet-row {
    display: flex;
    align-items: center;
    gap: 10px;
    flex-wrap: wrap;
  }
  .pet-head > div {
    flex: 1;
    display: flex;
    flex-direction: column;
  }
  .pet-head small,
  .pet-row > span {
    color: var(--muted);
    font-size: 13px;
  }
  .pet-row > span {
    min-width: 74px;
  }
  .swatches,
  .accs,
  .seg {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
  }
  .swatch {
    width: 30px;
    height: 30px;
    border-radius: 50%;
    border: 3px solid var(--surface-2);
    outline: 2px solid transparent;
    background: var(--c);
    cursor: pointer;
  }
  .swatch.rainbow {
    background: conic-gradient(#e0463f, #f7d23a, #3fd66a, #3a8fe0, #b04fe0, #e0463f);
  }
  .swatch.on {
    outline-color: var(--accent);
  }
  .acc {
    display: grid;
    place-items: center;
    width: 46px;
    height: 46px;
    border-radius: 10px;
    border: 1px solid transparent;
    background: color-mix(in srgb, var(--text) 16%, var(--surface));
    color: var(--muted);
    cursor: pointer;
  }
  .acc.on {
    border-color: var(--accent);
  }
  .seg button {
    padding: 7px 12px;
    border-radius: 999px;
    border: 1px solid transparent;
    background: var(--surface);
    color: var(--text);
    font: inherit;
    font-size: 13px;
    cursor: pointer;
  }
  .seg button.on {
    border-color: var(--accent);
    color: var(--accent);
  }
  .pet-search {
    width: 100%;
    margin: 4px 0 12px;
  }
  .new.xmas {
    color: #fff;
    background: linear-gradient(90deg, #c8202b, #1f7a3c);
  }
  .new {
    margin-left: 6px;
    padding: 2px 7px;
    border-radius: 999px;
    font-size: 11px;
    font-weight: 600;
    vertical-align: middle;
    color: var(--accent-contrast, #fff);
    background: var(--accent);
  }
  .cape-img.none {
    display: grid;
    place-items: center;
    color: var(--muted);
    background: var(--surface-3);
  }
  .library {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(96px, 1fr));
    gap: 10px;
  }
  .lib-item {
    position: relative;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 6px;
    font-size: 12px;
  }
  .lib-item span {
    max-width: 100%;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .lib-thumb {
    width: 96px;
    height: 96px;
    display: grid;
    place-items: center;
    border-radius: 14px;
    background: var(--surface-2);
    border: 1.5px solid transparent;
    transition: border-color 0.15s;
  }
  .lib-thumb:hover:not(:disabled) {
    border-color: var(--accent);
  }
  .lib-thumb :global(canvas) {
    image-rendering: pixelated;
  }
  .del {
    position: absolute;
    top: 4px;
    right: 4px;
    width: 22px;
    height: 22px;
    display: grid;
    place-items: center;
    border-radius: 7px;
    color: var(--muted);
    background: var(--surface);
    opacity: 0;
    transition: opacity 0.15s;
  }
  .lib-item:hover .del {
    opacity: 1;
  }
  .del:hover {
    color: var(--danger);
  }
  .upload {
    display: flex;
    gap: 20px;
  }
  .preview {
    border-radius: 14px;
    background: var(--surface-2);
  }
  .upload-form {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: 16px;
  }
  .field {
    display: flex;
    flex-direction: column;
    gap: 7px;
  }
  .field > span {
    font-size: 12px;
    font-weight: 600;
    color: var(--muted);
  }
  .check {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 13px;
  }
  .check input {
    accent-color: var(--accent);
    width: 16px;
    height: 16px;
  }
</style>
