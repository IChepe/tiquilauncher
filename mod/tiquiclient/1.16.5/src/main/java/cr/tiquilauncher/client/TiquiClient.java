package cr.tiquilauncher.client;

import com.mojang.blaze3d.platform.InputConstants;
import cr.tiquilauncher.client.mc.McGame;
import cr.tiquilauncher.client.mc.McGfx;
import cr.tiquilauncher.client.modules.PvpHud;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public class TiquiClient implements ClientModInitializer {
	public static KeyMapping MENU;

	@Override
	public void onInitializeClient() {
		Core.init(new McGame());
		MENU = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.tiquiclient.menu", InputConstants.Type.KEYSYM,
				GLFW.GLFW_KEY_RIGHT_SHIFT, "key.categories.tiquiclient"));

		ClientTickEvents.START_CLIENT_TICK.register(mc -> Core.preTick());
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			Core.tick();
			while (MENU.consumeClick()) Core.openMenu();
		});
		HudRenderCallback.EVENT.register((g, partialTick) -> Core.renderHud(new McGfx(g)));
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			if (world.isClientSide) {
				Vec3 eye = player.getEyePosition(1f);
				HitResult at = Minecraft.getInstance().hitResult;
				double d = eye.distanceTo(at instanceof EntityHitResult && ((EntityHitResult) at).getEntity() == entity
						? at.getLocation() : entity.position().add(0, entity.getBbHeight() / 2, 0));
				PvpHud.onAttack(entity.getId(), d, entity instanceof LivingEntity);
			}
			return InteractionResult.PASS;
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> Config.save());
	}
}
