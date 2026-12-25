package cr.tiquilauncher.capes;

/** Aquí no hay menú: todo se muestra. (TiquiClient tiene su propia versión con ajustes.) */
public final class ClientSettings {
	public static final Always CAPES = new Always(), WINGS = CAPES, HATS = CAPES, PETS = CAPES;

	public static final class Always {
		public boolean on() {
			return true;
		}
	}

	private ClientSettings() {
	}
}
