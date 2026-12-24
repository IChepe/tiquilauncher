package cr.tiquilauncher.client.platform;

/** Un efecto de poción activo. {@code handle} es lo que el adaptador necesita para dibujar su ícono. */
public final class Effect {
	public final Object handle;
	public final String name, duration;

	public Effect(Object handle, String name, int amplifier, String duration) {
		this.handle = handle;
		this.name = amplifier > 0 ? name + " " + (amplifier + 1) : name;
		this.duration = duration;
	}
}
