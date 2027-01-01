package de.novaclient.fx;

/** The skies; the order is the number used in {@code fx_sky.fsh}. Colors: top, horizon, accent. */
public enum SkyStyle {
	NEBULA("Nebel", 0xFF0B0620, 0xFF241248, 0xFFB45CFF),
	AURORA("Polarlicht", 0xFF030818, 0xFF0A2230, 0xFF3BFFB0),
	GALAXY("Galaxie", 0xFF02030C, 0xFF0B1030, 0xFF7FA8FF),
	RETRO_SUN("Retro-Sonne", 0xFF1A0838, 0xFFFF5A8A, 0xFFFFC04D),
	BLACK_HOLE("Schwarzes Loch", 0xFF010104, 0xFF120A08, 0xFFFF9A3C),
	STORM("Gewitter", 0xFF0A0D14, 0xFF232B38, 0xFFB9D4FF),
	DREAM("Traumwolken", 0xFF5B7FE8, 0xFFFFC7E6, 0xFFFFF4FB),
	GRADIENT("Farbverlauf", 0xFF1B1E5A, 0xFFFF9E7A, 0xFFFFE3B0);

	private final String title;
	private final int top;
	private final int horizon;
	private final int accent;

	SkyStyle(String title, int top, int horizon, int accent) {
		this.title = title;
		this.top = top;
		this.horizon = horizon;
		this.accent = accent;
	}

	public String title() {
		return title;
	}

	public int top() {
		return top;
	}

	public int horizon() {
		return horizon;
	}

	public int accent() {
		return accent;
	}
}
