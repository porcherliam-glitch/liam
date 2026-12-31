package de.liamclient.gui;

import de.liamclient.Modules;

/** Colors of the client (ARGB). */
public final class Theme {
	public static final int WINDOW = 0xF2131318;
	public static final int SIDEBAR = 0xF20D0D11;
	public static final int FIELD = 0xFF1D1D25;
	public static final int HOVER = 0xFF252530;
	public static final int PILL = 0xD90A0A0C;
	public static final int PILL_INNER = 0xFF1C1C22;
	public static final int TEXT = 0xFFF2F2F5;
	public static final int MUTED = 0xFF8A8A96;
	public static final int SWITCH_OFF = 0xFF3A3A44;

	private Theme() {
	}

	public static int accent() {
		return switch (Modules.CLIENT.accent()) {
			case "Blau" -> 0xFF4C9DFF;
			case "Rot" -> 0xFFFF4D5E;
			case "Grün" -> 0xFF45D483;
			case "Pink" -> 0xFFFF6EC7;
			case "Weiß" -> 0xFFD8D8E0;
			default -> 0xFFA878FF;
		};
	}

	/** The same color with another opacity (0 to 1). */
	public static int fade(int color, float opacity) {
		int alpha = Math.max(0, Math.min(255, Math.round((color >>> 24) * opacity)));
		return alpha << 24 | color & 0xFFFFFF;
	}
}
