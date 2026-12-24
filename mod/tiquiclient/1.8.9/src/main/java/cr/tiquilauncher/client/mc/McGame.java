package cr.tiquilauncher.client.mc;

import cr.tiquilauncher.client.platform.Effect;
import cr.tiquilauncher.client.platform.Face;
import cr.tiquilauncher.client.platform.Game;
import cr.tiquilauncher.client.platform.GameKey;
import cr.tiquilauncher.client.platform.Stack;
import cr.tiquilauncher.client.screen.TiquiScreen;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.SettingsScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.Window;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import org.apache.logging.log4j.LogManager;
import org.lwjgl.BufferUtils;
import org.lwjgl.input.Cursor;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Minecraft 1.8.9. */
public final class McGame extends Game {
	private static Cursor noCursor;

	private static MinecraftClient mc() {
		return MinecraftClient.getInstance();
	}

	@Override
	public String version() {
		return "1.8.9";
	}

	@Override
	public Path configDir() {
		return FabricLoader.getInstance().getConfigDir();
	}

	@Override
	public boolean modLoaded(String id) {
		return FabricLoader.getInstance().isModLoaded(id);
	}

	/** Sodium, Lithium y compañía no existen para 1.8.9. */
	@Override
	public boolean hasFpsBoost() {
		return false;
	}

	@Override
	public void execute(Runnable r) {
		mc().submit(r);
	}

	@Override
	public boolean onRenderThread() {
		return mc().isOnThread();
	}

	/** Textura registrada con su identificador. */
	private static final class Tex {
		final Identifier id;
		final NativeImageBackedTexture texture;

		Tex(Identifier id, NativeImageBackedTexture texture) {
			this.id = id;
			this.texture = texture;
		}
	}

	/** Identificador para dibujar una textura de createTexture. */
	public static Identifier id(Object texture) {
		return ((Tex) texture).id;
	}

	static NativeImageBackedTexture texture(Object texture) {
		return ((Tex) texture).texture;
	}

	@Override
	public Object createTexture(String name, int w, int h, int[] argb) {
		Tex t = new Tex(new Identifier("tiquiclient", name), new NativeImageBackedTexture(w, h));
		updateTexture(t, argb);
		mc().getTextureManager().loadTexture(t.id, t.texture);
		return t;
	}

	@Override
	public void updateTexture(Object texture, int[] argb) {
		NativeImageBackedTexture t = ((Tex) texture).texture;
		System.arraycopy(argb, 0, t.getPixels(), 0, t.getPixels().length);
		t.upload();
	}

	@Override
	public int windowWidth() {
		return mc().width;
	}

	@Override
	public int windowHeight() {
		return mc().height;
	}

	@Override
	public double guiScale() {
		return new Window(mc()).getScaleFactor();
	}

	@Override
	public float textWidth(String s, Face face) {
		return face == Face.MC ? mc().textRenderer.getStringWidth(s) : SoraFont.get(face).width(s);
	}

	@Override
	public boolean screenOpen() {
		return mc().currentScreen != null;
	}

	@Override
	public TiquiScreen screen() {
		return mc().currentScreen instanceof HostScreen ? ((HostScreen) mc().currentScreen).content : null;
	}

	@Override
	public void setScreen(TiquiScreen s) {
		mc().setScreen(s == null ? null : HostScreen.of(s));
	}

	@Override
	public void openSingleplayer() {
		mc().setScreen(new SelectWorldScreen(mc().currentScreen));
	}

	@Override
	public void openMultiplayer() {
		mc().setScreen(new MultiplayerScreen(mc().currentScreen));
	}

	@Override
	public void openOptions() {
		mc().setScreen(new SettingsScreen(mc().currentScreen, mc().options));
	}

	@Override
	public void quit() {
		mc().scheduleStop();
	}

	@Override
	public void cursorVisible(boolean v) {
		try {
			if (!v && noCursor == null) {
				int s = Math.max(1, Cursor.getMinCursorSize());
				noCursor = new Cursor(s, s, 0, 0, 1, BufferUtils.createIntBuffer(s * s), null);
			}
			Mouse.setNativeCursor(v ? null : noCursor);
		} catch (Exception e) {
			LogManager.getLogger("TiquiClient").debug("Cursor: {}", e.toString());
		}
	}

	@Override
	public boolean rawKeyDown(int k) {
		int c = KeyCodes.lwjgl(k);
		return c != 0 && Keyboard.isKeyDown(c);
	}

	@Override
	public String rawKeyName(int k) {
		int c = KeyCodes.lwjgl(k);
		return c == 0 ? "?" : GameOptions.getFormattedNameForKeyCode(c);
	}

	private static KeyBinding key(GameKey k) {
		GameOptions o = mc().options;
		switch (k) {
			case FORWARD:
				return o.forwardKey;
			case LEFT:
				return o.leftKey;
			case BACK:
				return o.backKey;
			case RIGHT:
				return o.rightKey;
			case JUMP:
				return o.jumpKey;
			case ATTACK:
				return o.attackKey;
			case USE:
				return o.useKey;
			case SNEAK:
				return o.sneakKey;
			default:
				return o.sprintKey;
		}
	}

	@Override
	public boolean keyDown(GameKey k) {
		return key(k).isPressed();
	}

	@Override
	public void setKeyDown(GameKey k, boolean down) {
		KeyBinding.setKeyPressed(key(k).getCode(), down);
	}

	@Override
	public boolean keyPhysical(GameKey k) {
		int c = key(k).getCode();
		return c > 0 && c < Keyboard.KEYBOARD_SIZE && Keyboard.isKeyDown(c);
	}

	@Override
	public String keyName(GameKey k) {
		return GameOptions.getFormattedNameForKeyCode(key(k).getCode());
	}

	@Override
	public boolean inWorld() {
		return mc().world != null && mc().player != null;
	}

	@Override
	public boolean hudHidden() {
		return mc().options.hudHidden || mc().options.debugEnabled;
	}

	@Override
	public int fps() {
		return MinecraftClient.getCurrentFps();
	}

	@Override
	public int ping() {
		PlayerListEntry info = mc().getNetworkHandler() == null ? null : mc().getNetworkHandler().getPlayerListEntry(mc().player.getUuid());
		return info == null ? -1 : info.getLatency();
	}

	@Override
	public boolean localServer() {
		return mc().isIntegratedServerRunning();
	}

	@Override
	public String serverAddress() {
		return mc().getCurrentServerEntry() == null ? null : mc().getCurrentServerEntry().address;
	}

	@Override
	public String userName() {
		return mc().getSession().getUsername();
	}

	@Override
	public UUID userId() {
		return mc().player != null ? mc().player.getUuid() : mc().getSession().getProfile().getId();
	}

	@Override
	public UUID accountId() {
		UUID id = mc().getSession().getProfile().getId();
		return id != null || mc().player == null ? id : mc().player.getUuid();
	}

	@Override
	public String accessToken() {
		return mc().getSession().getAccessToken();
	}

	@Override
	public long gameTime() {
		return mc().world.getLastUpdateTime();
	}

	@Override
	public double x() {
		return mc().player.x;
	}

	@Override
	public double y() {
		return mc().player.y;
	}

	@Override
	public double z() {
		return mc().player.z;
	}

	@Override
	public double stepDistance() {
		return Math.hypot(mc().player.x - mc().player.prevX, mc().player.z - mc().player.prevZ);
	}

	@Override
	public int facing() {
		return mc().player.getHorizontalDirection().getHorizontal();
	}

	@Override
	public String biome() {
		return mc().world.getBiome(new BlockPos(mc().player)).name;
	}

	@Override
	public int hurtTime() {
		return mc().player.hurtTime;
	}

	@Override
	public float yaw() {
		return mc().player.yaw;
	}

	@Override
	public float pitch() {
		return mc().player.pitch;
	}

	@Override
	public List<Effect> effects() {
		List<Effect> l = new ArrayList<>();
		for (StatusEffectInstance e : mc().player.getStatusEffectInstances()) {
			StatusEffect s = StatusEffect.STATUS_EFFECTS[e.getEffectId()];
			l.add(new Effect(s.hasIcon() ? s.getIconLevel() : -1, I18n.translate(s.getTranslationKey()), e.getAmplifier(), StatusEffect.getFormattedDuration(e)));
		}
		return l;
	}

	private static Stack stack(ItemStack s) {
		return new Stack(s, s.count, s.isDamageable() ? s.getMaxDamage() : 0, s.getDamage());
	}

	@Override
	public List<Stack> equipment(boolean hand) {
		List<Stack> l = new ArrayList<>();
		for (int i = 3; i >= 0; i--) if (mc().player.inventory.armor[i] != null) l.add(stack(mc().player.inventory.armor[i]));
		ItemStack h = mc().player.inventory.getMainHandStack();
		if (hand && h != null) l.add(stack(h));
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
		for (ItemStack s : mc().player.inventory.main) if (s != null && s.getItem() == Items.ARROW) n += s.count;
		return n;
	}

	@Override
	public int perspective() {
		return mc().options.perspective;
	}

	@Override
	public void setPerspective(int p) {
		mc().options.perspective = p;
		mc().worldRenderer.scheduleTerrainUpdate();
	}

	@Override
	public boolean smoothCamera() {
		return mc().options.smoothCameraEnabled;
	}

	@Override
	public void setSmoothCamera(boolean on) {
		mc().options.smoothCameraEnabled = on;
	}

	@Override
	public void setHitboxes(boolean on) {
		mc().getEntityRenderManager().setRenderHitboxes(on);
	}
}
