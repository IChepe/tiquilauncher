package cr.tiquilauncher.capes;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;

import java.util.UUID;

final class PruebaJuego {
	private static final Minecraft mc = Minecraft.getInstance();

	static void ejecutar(Runnable r) {
		mc.execute(r);
	}

	static boolean enMenu() {
		return Mundo.enMenu();
	}

	static boolean enMundo() {
		return mc.player != null && mc.level != null;
	}

	static UUID yo() {
		return mc.player.getUUID();
	}

	static void camara(int n) {
		Mundo.mirar();
		mc.options.setCameraType(CameraType.values()[n]);
	}

	static void jugador(int n, UUID id, double x, double y, double z) {
		RemotePlayer p = Mundo.nuevo(new GameProfile(id, "P" + (n + 1)));
		p.setId(900000 + n);
		p.setNoGravity(true);
		Mundo.poner(p, mc.player.getX() + x, mc.player.getY() + y, mc.player.getZ() + z);
		p.setYBodyRot(160);
		p.setYHeadRot(160);
		p.yBodyRotO = p.yHeadRotO = 160;
		Mundo.agregar(p);
	}

	static void captura(String nombre) {
		Mundo.captura(nombre + ".png");
	}

	static void salir() {
		mc.stop();
	}

	private PruebaJuego() {
	}
}
