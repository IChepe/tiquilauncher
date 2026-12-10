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

import java.util.List;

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

	public static final List<Module> ALL = List.of(
			new HudModules.Fps(), new HudModules.Cps(), new Keystrokes(), new HudModules.Armor(),
			ZOOM, FREELOOK, new Toggles.Sneak(), new Toggles.Sprint(),
			new HudModules.Potions(), new HudModules.Coords(), FULLBRIGHT, new HudModules.Clock(),
			new HudModules.Ping(), new HudModules.Memory(),
			new PvpHud.Reach(), new PvpHud.Combo(), new PvpHud.Speed(), new PvpHud.Arrows(), new PvpHud.Server(), new PvpHud.Day(),
			CROSSHAIR, NO_HURT_CAM, LOW_FIRE, new Visuals.Hitboxes(), TIME, WEATHER, SCOREBOARD,
			FPS_BOOST);

	public static List<HudModule> hud() {
		return ALL.stream().filter(m -> m instanceof HudModule).map(m -> (HudModule) m).toList();
	}

	private Modules() {
	}
}
