package cr.tiquilauncher.client.mc;

import org.lwjgl.input.Keyboard;

/** Traduce teclas entre GLFW (lo que usa el núcleo común) y LWJGL 2. */
final class KeyCodes {
	private static final int[] TO_LWJGL = new int[512], TO_GLFW = new int[256];

	static {
		for (char c = 'A'; c <= 'Z'; c++) map(c, Keyboard.getKeyIndex(String.valueOf(c)));
		for (int d = 0; d <= 9; d++) {
			map('0' + d, Keyboard.getKeyIndex(String.valueOf(d)));
			map(320 + d, Keyboard.getKeyIndex("NUMPAD" + d));
		}
		for (int f = 1; f <= 19; f++) map(289 + f, Keyboard.getKeyIndex("F" + f));
		map(32, Keyboard.KEY_SPACE);
		map(39, Keyboard.KEY_APOSTROPHE);
		map(44, Keyboard.KEY_COMMA);
		map(45, Keyboard.KEY_MINUS);
		map(46, Keyboard.KEY_PERIOD);
		map(47, Keyboard.KEY_SLASH);
		map(59, Keyboard.KEY_SEMICOLON);
		map(61, Keyboard.KEY_EQUALS);
		map(91, Keyboard.KEY_LBRACKET);
		map(92, Keyboard.KEY_BACKSLASH);
		map(93, Keyboard.KEY_RBRACKET);
		map(96, Keyboard.KEY_GRAVE);
		map(256, Keyboard.KEY_ESCAPE);
		map(257, Keyboard.KEY_RETURN);
		map(258, Keyboard.KEY_TAB);
		map(259, Keyboard.KEY_BACK);
		map(260, Keyboard.KEY_INSERT);
		map(261, Keyboard.KEY_DELETE);
		map(262, Keyboard.KEY_RIGHT);
		map(263, Keyboard.KEY_LEFT);
		map(264, Keyboard.KEY_DOWN);
		map(265, Keyboard.KEY_UP);
		map(266, Keyboard.KEY_PRIOR);
		map(267, Keyboard.KEY_NEXT);
		map(268, Keyboard.KEY_HOME);
		map(269, Keyboard.KEY_END);
		map(280, Keyboard.KEY_CAPITAL);
		map(281, Keyboard.KEY_SCROLL);
		map(282, Keyboard.KEY_NUMLOCK);
		map(283, Keyboard.KEY_SYSRQ);
		map(284, Keyboard.KEY_PAUSE);
		map(330, Keyboard.KEY_DECIMAL);
		map(331, Keyboard.KEY_DIVIDE);
		map(332, Keyboard.KEY_MULTIPLY);
		map(333, Keyboard.KEY_SUBTRACT);
		map(334, Keyboard.KEY_ADD);
		map(335, Keyboard.KEY_NUMPADENTER);
		map(340, Keyboard.KEY_LSHIFT);
		map(341, Keyboard.KEY_LCONTROL);
		map(342, Keyboard.KEY_LMENU);
		map(343, Keyboard.KEY_LMETA);
		map(344, Keyboard.KEY_RSHIFT);
		map(345, Keyboard.KEY_RCONTROL);
		map(346, Keyboard.KEY_RMENU);
		map(347, Keyboard.KEY_RMETA);
		map(348, Keyboard.KEY_APPS);
	}

	private static void map(int glfw, int lwjgl) {
		if (lwjgl <= 0) return;
		TO_LWJGL[glfw] = lwjgl;
		TO_GLFW[lwjgl] = glfw;
	}

	/** 0 (KEY_NONE) si no existe. */
	static int lwjgl(int glfw) {
		return glfw >= 0 && glfw < TO_LWJGL.length ? TO_LWJGL[glfw] : 0;
	}

	/** -1 si no existe. */
	static int glfw(int lwjgl) {
		return lwjgl > 0 && lwjgl < TO_GLFW.length && TO_GLFW[lwjgl] != 0 ? TO_GLFW[lwjgl] : -1;
	}

	private KeyCodes() {
	}
}
