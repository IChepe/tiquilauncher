package cr.tiquilauncher.client;

import cr.tiquilauncher.client.module.HudModule;
import cr.tiquilauncher.client.module.Module;
import cr.tiquilauncher.client.modules.Freelook;
import cr.tiquilauncher.client.modules.HudModules;
import cr.tiquilauncher.client.modules.Keystrokes;
import cr.tiquilauncher.client.modules.Simple;
import cr.tiquilauncher.client.modules.PvpHud;
import cr.tiquilauncher.client.modules.Toggles;
import cr.tiquilauncher.client.modules.Visuals;
import cr.tiquilauncher.client.modules.Zoom;
import cr.tiquilauncher.client.platform.Game;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public final class Modules {
	public static final Simple.FpsBoost FPS_BOOST = new Simple.FpsBoost();
	public static final Zoom ZOOM = new Zoom();
	public static final Freelook FREELOOK = new Freelook();
	public static final Simple.Fullbright FULLBRIGHT = new Simple.Fullbright();
	public static final Visuals.Crosshair CROSSHAIR = new Visuals.Crosshair();
	public static final Visuals.TimeChanger TIME = new Visuals.TimeChanger();
	public static final Visuals.Weather WEATHER = new Visuals.Weather();
	public static final Visuals.NoHurtCam NO_HURT_CAM = new Visuals.NoHurtCam();
	public static final Visuals.LowFire LOW_FIRE = new Visuals.LowFire();
	public static final Visuals.Scoreboard SCOREBOARD = new Visuals.Scoreboard();

	public static final List<Module> ALL = list(
			new HudModules.Fps(), new HudModules.Cps(), new Keystrokes(), new HudModules.Armor(),
			ZOOM, FREELOOK, new Toggles.Sneak(), new Toggles.Sprint(),
			new HudModules.Potions(), new HudModules.Coords(), FULLBRIGHT, new HudModules.Clock(),
			new HudModules.Ping(), new HudModules.Memory(),
			new PvpHud.Reach(), new PvpHud.Combo(), new PvpHud.Speed(), new PvpHud.Arrows(), new PvpHud.Server(), new PvpHud.Day(),
			CROSSHAIR, NO_HURT_CAM, LOW_FIRE, new Visuals.Hitboxes(), TIME, WEATHER, SCOREBOARD,
			FPS_BOOST);

	private static final List<HudModule> HUD = ALL.stream().filter(m -> m instanceof HudModule).map(m -> (HudModule) m).collect(Collectors.toList());

	private static List<Module> list(Module... all) {
		List<Module> l = new ArrayList<>(Arrays.asList(all));
		if (!Game.get().hasFpsBoost()) l.remove(FPS_BOOST);
		return l;
	}

	public static List<HudModule> hud() {
		return HUD;
	}

	public static long enabledCount() {
		return ALL.stream().filter(Module::enabled).count();
	}

	private Modules() {
	}
}
