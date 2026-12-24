package cr.tiquilauncher.client.mc;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import cr.tiquilauncher.client.platform.Effect;
import cr.tiquilauncher.client.platform.Face;
import cr.tiquilauncher.client.platform.Game;
import cr.tiquilauncher.client.platform.GameKey;
import cr.tiquilauncher.client.platform.Stack;
import cr.tiquilauncher.client.screen.TiquiScreen;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Minecraft 1.21.11. */
public final class McGame extends Game {
	private final Minecraft mc = Minecraft.getInstance();

	@Override
	public String version() {
		return SharedConstants.getCurrentVersion().name();
	}

	@Override
	public Path configDir() {
		return FabricLoader.getInstance().getConfigDir();
	}

	@Override
	public boolean modLoaded(String id) {
		return FabricLoader.getInstance().isModLoaded(id);
	}

	@Override
	public void execute(Runnable r) {
		mc.execute(r);
	}

	@Override
	public boolean onRenderThread() {
		return RenderSystem.isOnRenderThread();
	}

	/** Textura registrada con su identificador. */
	private record Tex(ClientAsset.ResourceTexture asset, DynamicTexture texture) {
	}

	/** Identificador para dibujar una textura de createTexture. */
	public static Identifier id(Object texture) {
		return ((Tex) texture).asset.texturePath();
	}

	/** La misma textura como la pide PlayerSkin (capa y élitra). */
	public static ClientAsset.Texture asset(Object texture) {
		return ((Tex) texture).asset;
	}

	private static void fill(NativeImage img, int[] argb) {
		int w = img.getWidth(), h = img.getHeight();
		for (int y = 0, i = 0; y < h; y++)
			for (int x = 0; x < w; x++, i++) img.setPixel(x, y, argb[i]);
	}

	@Override
	public Object createTexture(String name, int w, int h, int[] argb) {
		NativeImage img = new NativeImage(w, h, false);
		fill(img, argb);
		Identifier id = Identifier.fromNamespaceAndPath("tiquiclient", name);
		DynamicTexture t = new DynamicTexture(() -> "tiquiclient/" + name, img);
		mc.getTextureManager().register(id, t);
		return new Tex(new ClientAsset.ResourceTexture(id, id), t);
	}

	@Override
	public void updateTexture(Object texture, int[] argb) {
		DynamicTexture t = ((Tex) texture).texture;
		if (t.getPixels() == null) return;
		fill(t.getPixels(), argb);
		t.upload();
	}

	@Override
	public int windowWidth() {
		return mc.getWindow().getWidth();
	}

	@Override
	public int windowHeight() {
		return mc.getWindow().getHeight();
	}

	@Override
	public double guiScale() {
		return mc.getWindow().getGuiScale();
	}

	@Override
	public float textWidth(String s, Face face) {
		return face == Face.MC ? mc.font.width(s) : mc.font.getSplitter().stringWidth(McGfx.comp(s, face));
	}

	@Override
	public boolean screenOpen() {
		return mc.screen != null;
	}

	@Override
	public TiquiScreen screen() {
		return mc.screen instanceof HostScreen h ? h.content : null;
	}

	@Override
	public void setScreen(TiquiScreen s) {
		mc.setScreen(s == null ? null : HostScreen.of(s));
	}

	@Override
	public void openSingleplayer() {
		mc.setScreen(new SelectWorldScreen(mc.screen));
	}

	@Override
	public void openMultiplayer() {
		mc.setScreen(new JoinMultiplayerScreen(mc.screen));
	}

	@Override
	public void openOptions() {
		mc.setScreen(new OptionsScreen(mc.screen, mc.options));
	}

	@Override
	public void quit() {
		mc.stop();
	}

	@Override
	public void cursorVisible(boolean v) {
		GLFW.glfwSetInputMode(mc.getWindow().handle(), GLFW.GLFW_CURSOR, v ? GLFW.GLFW_CURSOR_NORMAL : GLFW.GLFW_CURSOR_HIDDEN);
	}

	@Override
	public boolean rawKeyDown(int k) {
		return InputConstants.isKeyDown(mc.getWindow(), k);
	}

	@Override
	public String rawKeyName(int k) {
		return InputConstants.Type.KEYSYM.getOrCreate(k).getDisplayName().getString();
	}

	private KeyMapping key(GameKey k) {
		return switch (k) {
			case FORWARD -> mc.options.keyUp;
			case LEFT -> mc.options.keyLeft;
			case BACK -> mc.options.keyDown;
			case RIGHT -> mc.options.keyRight;
			case JUMP -> mc.options.keyJump;
			case ATTACK -> mc.options.keyAttack;
			case USE -> mc.options.keyUse;
			case SNEAK -> mc.options.keyShift;
			case SPRINT -> mc.options.keySprint;
		};
	}

	@Override
	public boolean keyDown(GameKey k) {
		return key(k).isDown();
	}

	@Override
	public void setKeyDown(GameKey k, boolean down) {
		key(k).setDown(down);
	}

	@Override
	public boolean keyPhysical(GameKey k) {
		InputConstants.Key b = KeyBindingHelper.getBoundKeyOf(key(k));
		return b.getType() == InputConstants.Type.KEYSYM && b.getValue() >= 0 && rawKeyDown(b.getValue());
	}

	@Override
	public String keyName(GameKey k) {
		return key(k).getTranslatedKeyMessage().getString();
	}

	@Override
	public boolean inWorld() {
		return mc.level != null && mc.player != null;
	}

	@Override
	public boolean hudHidden() {
		return mc.options.hideGui || mc.debugEntries.isOverlayVisible();
	}

	@Override
	public int fps() {
		return mc.getFps();
	}

	@Override
	public int ping() {
		var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
		return info == null ? -1 : info.getLatency();
	}

	@Override
	public boolean localServer() {
		return mc.isLocalServer();
	}

	@Override
	public String serverAddress() {
		return mc.getCurrentServer() == null ? null : mc.getCurrentServer().ip;
	}

	@Override
	public String userName() {
		return mc.getUser().getName();
	}

	@Override
	public UUID userId() {
		return mc.player != null ? mc.player.getUUID() : mc.getUser().getProfileId();
	}

	@Override
	public UUID accountId() {
		UUID id = mc.getUser().getProfileId();
		return id != null || mc.player == null ? id : mc.player.getUUID();
	}

	@Override
	public String accessToken() {
		return mc.getUser().getAccessToken();
	}

	@Override
	public long gameTime() {
		return mc.level.getGameTime();
	}

	@Override
	public double x() {
		return mc.player.getX();
	}

	@Override
	public double y() {
		return mc.player.getY();
	}

	@Override
	public double z() {
		return mc.player.getZ();
	}

	@Override
	public double stepDistance() {
		return Math.hypot(mc.player.getX() - mc.player.xo, mc.player.getZ() - mc.player.zo);
	}

	@Override
	public int facing() {
		return mc.player.getDirection().get2DDataValue();
	}

	@Override
	public String biome() {
		return mc.level.getBiome(mc.player.blockPosition()).unwrapKey().map(k -> k.identifier().getPath().replace('_', ' ')).orElse("?");
	}

	@Override
	public int hurtTime() {
		return mc.player.hurtTime;
	}

	@Override
	public float yaw() {
		return mc.player.getYRot();
	}

	@Override
	public float pitch() {
		return mc.player.getXRot();
	}

	@Override
	public List<Effect> effects() {
		List<Effect> l = new ArrayList<>();
		for (MobEffectInstance e : mc.player.getActiveEffects())
			l.add(new Effect(e.getEffect(), e.getEffect().value().getDisplayName().getString(), e.getAmplifier(), MobEffectUtil.formatDuration(e, 1f, mc.level.tickRateManager().tickrate()).getString()));
		return l;
	}

	private static Stack stack(ItemStack s) {
		return new Stack(s, s.getCount(), s.isDamageableItem() ? s.getMaxDamage() : 0, s.getDamageValue());
	}

	@Override
	public List<Stack> equipment(boolean hand) {
		List<Stack> l = new ArrayList<>();
		for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
			ItemStack s = mc.player.getItemBySlot(slot);
			if (!s.isEmpty()) l.add(stack(s));
		}
		if (hand && !mc.player.getMainHandItem().isEmpty()) l.add(stack(mc.player.getMainHandItem()));
		return l;
	}

	@Override
	public List<Stack> sampleArmor() {
		List<Stack> l = new ArrayList<>();
		for (Item i : new Item[]{Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS})
			l.add(stack(new ItemStack(i)));
		return l;
	}

	@Override
	public Stack arrow() {
		return stack(new ItemStack(Items.ARROW));
	}

	@Override
	public int arrowCount() {
		int n = 0;
		var inv = mc.player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (s.is(Items.ARROW) || s.is(Items.SPECTRAL_ARROW) || s.is(Items.TIPPED_ARROW)) n += s.getCount();
		}
		return n;
	}

	@Override
	public int perspective() {
		return mc.options.getCameraType().ordinal();
	}

	@Override
	public void setPerspective(int p) {
		mc.options.setCameraType(CameraType.values()[p]);
	}

	@Override
	public boolean smoothCamera() {
		return mc.options.smoothCamera;
	}

	@Override
	public void setSmoothCamera(boolean on) {
		mc.options.smoothCamera = on;
	}

	@Override
	public void setHitboxes(boolean on) {
		DebugScreenEntryStatus want = on ? DebugScreenEntryStatus.ALWAYS_ON : DebugScreenEntryStatus.NEVER;
		// setStatus guarda un archivo: solo si cambia.
		if (mc.debugEntries.getStatus(DebugScreenEntries.ENTITY_HITBOXES) != want) mc.debugEntries.setStatus(DebugScreenEntries.ENTITY_HITBOXES, want);
	}
}
