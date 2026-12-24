package cr.tiquilauncher.client.platform;

/** Un ítem para mostrar en el HUD. {@code handle} es el ItemStack de esa versión del juego. */
public final class Stack {
	public final Object handle;
	public final int count, maxDamage, damage;

	public Stack(Object handle, int count, int maxDamage, int damage) {
		this.handle = handle;
		this.count = count;
		this.maxDamage = maxDamage;
		this.damage = damage;
	}
}
