package cr.tiquilauncher.client.modules;

import cr.tiquilauncher.client.platform.Game;

/** Cuenta los clics de los últimos 1000 ms (lo alimenta MouseHandlerMixin). */
public final class CpsTracker {
	private static final long[] left = new long[64], right = new long[64];
	private static int li, ri;

	public static void click(int button) {
		long now = Game.millis();
		if (button == 0) left[li++ & 63] = now;
		else if (button == 1) right[ri++ & 63] = now;
	}

	private static int count(long[] arr) {
		long now = Game.millis();
		int n = 0;
		for (long t : arr) if (t != 0 && now - t <= 1000) n++;
		return n;
	}

	public static int left() {
		return count(left);
	}

	public static int right() {
		return count(right);
	}

	private CpsTracker() {
	}
}
