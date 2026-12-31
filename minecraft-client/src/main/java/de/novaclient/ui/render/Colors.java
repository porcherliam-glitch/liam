package de.novaclient.ui.render;

/** Color math; all colors are ARGB. */
public final class Colors {
	private Colors() {
	}

	/** The same color with its opacity multiplied. */
	public static int fade(int color, float opacity) {
		int alpha = Math.max(0, Math.min(255, Math.round((color >>> 24) * opacity)));
		return alpha << 24 | color & 0xFFFFFF;
	}

	public static int mix(int from, int to, float amount) {
		if (amount <= 0) {
			return from;
		}
		if (amount >= 1) {
			return to;
		}
		int result = 0;
		for (int shift = 0; shift < 32; shift += 8) {
			int a = from >>> shift & 0xFF;
			int b = to >>> shift & 0xFF;
			result |= Math.round(a + (b - a) * amount) << shift;
		}
		return result;
	}

	/** Adds the same amount to red, green and blue. */
	public static int shift(int color, int red, int green, int blue) {
		return color & 0xFF000000 | channel((color >> 16 & 0xFF) + red) << 16 | channel((color >> 8 & 0xFF) + green) << 8
				| channel((color & 0xFF) + blue);
	}

	private static int channel(int value) {
		return Math.max(0, Math.min(255, value));
	}

	/** Perceived brightness from 0 to 1. */
	public static float luminance(int color) {
		return (0.299F * (color >> 16 & 0xFF) + 0.587F * (color >> 8 & 0xFF) + 0.114F * (color & 0xFF)) / 255F;
	}

	public static int fromHsv(float hue, float saturation, float value, float alpha) {
		int rgb = java.awt.Color.HSBtoRGB(hue, saturation, value);
		return Math.round(alpha * 255) << 24 | rgb & 0xFFFFFF;
	}

	/** Hue, saturation and value from 0 to 1. */
	public static float[] toHsv(int color) {
		return java.awt.Color.RGBtoHSB(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, null);
	}

	public static String toHex(int color, boolean withAlpha) {
		return withAlpha && color >>> 24 != 0xFF ? String.format("#%08X", color) : String.format("#%06X", color & 0xFFFFFF);
	}

	/** Reads "#RRGGBB" or "#AARRGGBB"; null if the text is no color. */
	public static Integer parseHex(String text) {
		String digits = text.startsWith("#") ? text.substring(1) : text;
		if (!digits.matches("[0-9a-fA-F]{6}|[0-9a-fA-F]{8}")) {
			return null;
		}
		int value = (int) Long.parseLong(digits, 16);
		return digits.length() == 6 ? 0xFF000000 | value : value;
	}
}
