package cr.tiquilauncher.client.ui;

import cr.tiquilauncher.client.ClientSettings;
import cr.tiquilauncher.client.platform.Game;

import java.util.HashMap;
import java.util.Map;

/** Valores que se acercan suavemente a un objetivo (hover, interruptores, scroll). */
public final class Anim {
	private final Map<Object, Float> v = new HashMap<>();
	private long last = Game.millis();
	private float dt;

	public void frame() {
		long n = Game.millis();
		dt = Math.min(0.1f, (n - last) / 1000f);
		last = n;
	}

	public float to(Object key, float target, float speed) {
		float s = ClientSettings.animScale();
		float cur = v.getOrDefault(key, target);
		if (s <= 0) cur = target;
		else cur += (target - cur) * (1 - (float) Math.exp(-dt * speed / s));
		if (Math.abs(cur - target) < 0.002f) cur = target;
		v.put(key, cur);
		return cur;
	}

	public float to(Object key, boolean on, float speed) {
		return to(key, on ? 1f : 0f, speed);
	}

	public void set(Object key, float value) {
		v.put(key, value);
	}
}
