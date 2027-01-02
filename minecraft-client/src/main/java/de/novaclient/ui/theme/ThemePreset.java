package de.novaclient.ui.theme;

import java.util.Arrays;

/** Ready-made color schemes. */
public enum ThemePreset {
	NOVA("Nova", 0xFF9565FF, 0xFF537DFF, 0xFF090A10),
	OCEAN("Ozean", 0xFF38BDF8, 0xFF2DD4BF, 0xFF070C12),
	RUBY("Rubin", 0xFFFF5C7A, 0xFFFF8A4C, 0xFF0F090C),
	EMERALD("Smaragd", 0xFF34D399, 0xFFA3E635, 0xFF070D0B),
	AMBER("Bernstein", 0xFFFFB547, 0xFFFF6B4A, 0xFF0E0B08),
	MONO("Mono", 0xFFE7E8F0, 0xFF9A9DB0, 0xFF0A0A0C);

	private final String title;
	private final int primary;
	private final int secondary;
	private final int background;

	ThemePreset(String title, int primary, int secondary, int background) {
		this.title = title;
		this.primary = primary;
		this.secondary = secondary;
		this.background = background;
	}

	public String title() {
		return title;
	}

	public int primary() {
		return primary;
	}

	public int secondary() {
		return secondary;
	}

	public int background() {
		return background;
	}

	/** The preset with exactly these colors, or null for a custom theme. */
	public static ThemePreset matching(int primary, int secondary, int background) {
		return Arrays.stream(values())
				.filter(preset -> preset.primary == primary && preset.secondary == secondary && preset.background == background)
				.findFirst().orElse(null);
	}
}
