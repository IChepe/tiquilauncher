package cr.tiquilauncher.client.module;

import cr.tiquilauncher.client.ui.Icon;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

/** Un mod integrado de TiquiClient (FPS, Zoom, Freelook…). */
public abstract class Module {
	public final String id;
	public final String name;
	public final String desc;
	public final Category[] categories;
	public final Icon icon;
	public final List<Setting<?>> settings = new ArrayList<>();
	private boolean enabled;
	protected final Minecraft mc = Minecraft.getInstance();

	protected Module(String id, String name, String desc, Icon icon, boolean enabled, Category... categories) {
		this.id = id;
		this.name = name;
		this.desc = desc;
		this.icon = icon;
		this.enabled = enabled;
		this.categories = categories;
	}

	protected <S extends Setting<?>> S add(S s) {
		settings.add(s);
		return s;
	}

	public boolean enabled() {
		return enabled;
	}

	public void setEnabled(boolean on) {
		if (on == enabled) return;
		enabled = on;
		if (on) onEnable();
		else onDisable();
	}

	public void toggle() {
		setEnabled(!enabled);
	}

	/** Texto de categorías para la tarjeta, p. ej. "HUD · PvP". */
	public String categoryLabel() {
		StringBuilder b = new StringBuilder();
		for (Category c : categories) {
			if (b.length() > 0) b.append(" · ");
			b.append(c.label);
		}
		return b.toString();
	}

	public boolean in(Category c) {
		for (Category x : categories) if (x == c) return true;
		return false;
	}

	/** false = el usuario no puede apagarlo desde la tarjeta (p. ej. FPS Boost lo controla el launcher). */
	public boolean canToggle() {
		return true;
	}

	protected void onEnable() {
	}

	protected void onDisable() {
	}

	/** Cada tick del cliente, antes de que el juego procese el tick. */
	public void preTick() {
	}

	/** Cada tick del cliente, al final. */
	public void tick() {
	}
}
