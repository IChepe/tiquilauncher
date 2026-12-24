package cr.tiquilauncher.capes;

import net.minecraft.client.MinecraftClient;
import net.minecraft.world.level.LevelGeneratorType;
import net.minecraft.world.level.LevelInfo;

final class Mundo {
	static void crear(String name) {
		MinecraftClient.getInstance().startIntegratedServer(name, name,
				new LevelInfo(5, LevelInfo.GameMode.CREATIVE, false, false, LevelGeneratorType.FLAT).enableCommands());
	}

	private Mundo() {
	}
}
