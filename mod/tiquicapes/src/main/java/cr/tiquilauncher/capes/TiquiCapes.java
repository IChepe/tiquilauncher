package cr.tiquilauncher.capes;

/**
 * Punto de entrada para NeoForge y Forge, que exigen una clase @Mod. No hace nada: todo el
 * trabajo está en el mixin. (En Fabric y Quilt no se usa.)
 *
 * Minecraft 26.x ya no viene ofuscado, así que el mismo jar sirve en los cuatro cargadores.
 */
@net.neoforged.fml.common.Mod("tiquicapes")
@net.minecraftforge.fml.common.Mod("tiquicapes")
public final class TiquiCapes {
	public TiquiCapes() {}
}
