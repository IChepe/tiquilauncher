package cr.tiquilauncher.client;

import com.mojang.blaze3d.platform.InputConstants;
import cr.tiquilauncher.client.module.HudModule;
import cr.tiquilauncher.client.module.Module;
import cr.tiquilauncher.client.screen.HudEditorScreen;
import cr.tiquilauncher.client.screen.MenuScreen;
import cr.tiquilauncher.client.screen.TiquiScreen;
import cr.tiquilauncher.client.modules.PvpHud;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

public class TiquiClient implements ClientModInitializer {
	public static KeyMapping MENU;

	@Override
	public void onInitializeClient() {
		Config.load();
		MENU = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.tiquiclient.menu", InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_RIGHT_SHIFT, "key.categories.tiquiclient"));

		ClientTickEvents.START_CLIENT_TICK.register(mc -> {
			for (Module m : Modules.ALL) if (m.enabled()) m.preTick();
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			for (Module m : Modules.ALL) if (m.enabled()) m.tick();
			while (MENU.consumeClick()) {
				if (mc.screen == null && mc.level != null) mc.setScreen(new MenuScreen());
			}
		});
		HudRenderCallback.EVENT.register(TiquiClient::renderHud);
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			if (world.isClientSide) PvpHud.onAttack(entity);
			return InteractionResult.PASS;
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> Config.save());
	}

	private static void renderHud(GuiGraphics g, float partialTick) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.options.hideGui || mc.options.renderDebug) return;
		if (mc.screen instanceof HudEditorScreen) return;
		if (mc.screen instanceof TiquiScreen && ClientSettings.HIDE_HUD_IN_MENU.on()) return;
		int w = g.guiWidth(), h = g.guiHeight();
		for (HudModule m : Modules.hud()) {
			if (!m.enabled()) continue;
			g.pose().pushPose();
			g.pose().translate(m.x(w), m.y(h), 0);
			g.pose().scale(m.s(), m.s(), 1);
			m.render(g, false);
			g.pose().popPose();
		}
	}
}
