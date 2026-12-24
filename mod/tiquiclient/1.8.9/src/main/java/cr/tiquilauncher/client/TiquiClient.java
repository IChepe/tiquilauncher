package cr.tiquilauncher.client;

import cr.tiquilauncher.client.mc.McGame;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.input.Keyboard;

/** Minecraft 1.8.9: sin Fabric API, los eventos salen de los mixins. */
public class TiquiClient implements ClientModInitializer {
	/** La agrega GameOptionsMixin a los controles. Los textos van literales: los idiomas de un mod no se cargan sin API. */
	public static final KeyBinding MENU = new KeyBinding("Menú de TiquiClient", Keyboard.KEY_RSHIFT, "TiquiClient");

	@Override
	public void onInitializeClient() {
		Core.init(new McGame());
	}
}
