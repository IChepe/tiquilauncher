package cr.tiquilauncher.client.module;

public enum Category {
	HUD("HUD"), PVP("PvP"), MECHANIC("Mecánica"), VISUAL("Visual"), PERFORMANCE("Rendimiento"), SERVER("Servidor");

	public final String label;

	Category(String label) {
		this.label = label;
	}
}
