package com.ghostclient.render;

import java.util.Locale;

/**
 * Fixed ESP color presets selectable from a module setting.
 */
public final class EspColors {
	public static final String[] PRESETS = {"Pink", "Purple", "Red", "White", "Cyan", "Yellow", "Orange", "Green"};

	private EspColors() {
	}

	public static int resolve(String name, int fallback) {
		if (name == null) {
			return fallback;
		}
		return switch (name.toLowerCase(Locale.ROOT)) {
			case "pink" -> 0xFFFF5FD2;
			case "purple" -> 0xFFB46BFF;
			case "red" -> 0xFFFF5555;
			case "white" -> 0xFFF2F2F2;
			case "cyan" -> 0xFF4FE3FF;
			case "yellow" -> 0xFFFFFF00;
			case "orange" -> 0xFFFF9E64;
			case "green" -> 0xFF5CE07A;
			default -> fallback;
		};
	}
}
