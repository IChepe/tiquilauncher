package cr.tiquilauncher.client.mc;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import cr.tiquilauncher.client.mixin.MinecraftAccessor;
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
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Minecraft 1.16.5. */
public final class McGame extends Game {
	private final Minecraft mc = Minecraft.getInstance();

	@Override
	public String version() {
		return SharedConstants.getCurrentVersion().getName();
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
	private static final class Tex {
		final ResourceLocation id;
		final DynamicTexture texture;

		Tex(ResourceLocation id, DynamicTexture texture) {
			this.id = id;
			this.texture = texture;
		}
	}

	/** Identificador para dibujar una textura de createTexture. */
	public static ResourceLocation id(Object texture) {
		return ((Tex) texture).id;
	}

	private static void fill(NativeImage img, int[] argb) {
		int w = img.getWidth(), h = img.getHeight();
		for (int y = 0, i = 0; y < h; y++)
			for (int x = 0; x < w; x++, i++) {
				int c = argb[i]; // NativeImage guarda ABGR
				img.setPixelRGBA(x, y, c & 0xFF00FF00 | (c & 0xFF) << 16 | c >> 16 & 0xFF);
			}
	}

	@Override
	public Object createTexture(String name, int w, int h, int[] argb) {
		NativeImage img = new NativeImage(w, h, false);
		fill(img, argb);
		ResourceLocation id = new ResourceLocation("tiquiclient", name);
		DynamicTexture t = new DynamicTexture(img);
		mc.getTextureManager().register(id, t);
		return new Tex(id, t);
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
		return mc.screen instanceof HostScreen ? ((HostScreen) mc.screen).content : null;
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
		GLFW.glfwSetInputMode(mc.getWindow().getWindow(), GLFW.GLFW_CURSOR, v ? GLFW.GLFW_CURSOR_NORMAL : GLFW.GLFW_CURSOR_HIDDEN);
	}

	@Override
	public boolean rawKeyDown(int k) {
		return InputConstants.isKeyDown(mc.getWindow().getWindow(), k);
	}

	@Override
	public String rawKeyName(int k) {
		return InputConstants.Type.KEYSYM.getOrCreate(k).getDisplayName().getString();
	}

	private KeyMapping key(GameKey k) {
		switch (k) {
			case FORWARD:
				return mc.options.keyUp;
			case LEFT:
				return mc.options.keyLeft;
			case BACK:
				return mc.options.keyDown;
			case RIGHT:
				return mc.options.keyRight;
			case JUMP:
				return mc.options.keyJump;
			case ATTACK:
				return mc.options.keyAttack;
			case USE:
				return mc.options.keyUse;
			case SNEAK:
				return mc.options.keyShift;
			default:
				return mc.options.keySprint;
		}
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
		return mc.options.hideGui || mc.options.renderDebug;
	}

	@Override
	public int fps() {
		return MinecraftAccessor.tiqui$fps();
	}

	@Override
	public int ping() {
		PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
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
		return mc.player != null ? mc.player.getUUID() : mc.getUser().getGameProfile().getId();
	}

	@Override
	public UUID accountId() {
		UUID id = mc.getUser().getGameProfile().getId();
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
		return mc.level.getBiomeName(mc.player.blockPosition()).map(k -> k.location().getPath().replace('_', ' ')).orElse("?");
	}

	@Override
	public int hurtTime() {
		return mc.player.hurtTime;
	}

	@Override
	public float yaw() {
		return mc.player.yRot;
	}

	@Override
	public float pitch() {
		return mc.player.xRot;
	}

	@Override
	public List<Effect> effects() {
		List<Effect> l = new ArrayList<>();
		for (MobEffectInstance e : mc.player.getActiveEffects())
			l.add(new Effect(e.getEffect(), e.getEffect().getDisplayName().getString(), e.getAmplifier(), MobEffectUtil.formatDuration(e, 1f)));
		return l;
	}

	private static Stack stack(ItemStack s) {
		return new Stack(s, s.getCount(), s.isDamageableItem() ? s.getMaxDamage() : 0, s.getDamageValue());
	}

	@Override
	public List<Stack> equipment(boolean hand) {
		List<Stack> l = new ArrayList<>();
		for (ItemStack s : mc.player.getArmorSlots()) if (!s.isEmpty()) l.add(0, stack(s));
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
		Inventory inv = mc.player.inventory;
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (s.getItem() == Items.ARROW || s.getItem() == Items.SPECTRAL_ARROW || s.getItem() == Items.TIPPED_ARROW) n += s.getCount();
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
		mc.getEntityRenderDispatcher().setRenderHitBoxes(on);
	}
}
