package de.novaclient.fx;

import java.util.Arrays;
import java.util.Comparator;

/** The skies; the order is the number used in {@code fx_sky.fsh}. Colors: top, horizon, accent. */
public enum SkyStyle {
	NEBULA("Nebel", 0xFF0B0620, 0xFF241248, 0xFFB45CFF),
	AURORA("Polarlicht", 0xFF030818, 0xFF0A2230, 0xFF3BFFB0),
	GALAXY("Galaxie", 0xFF02030C, 0xFF0B1030, 0xFF7FA8FF),
	RETRO_SUN("Retro-Sonne", 0xFF1A0838, 0xFFFF5A8A, 0xFFFFC04D),
	BLACK_HOLE("Schwarzes Loch", 0xFF010104, 0xFF120A08, 0xFFFF9A3C),
	STORM("Gewitter", 0xFF0A0D14, 0xFF232B38, 0xFFB9D4FF),
	DREAM("Traumwolken", 0xFF5B7FE8, 0xFFFFC7E6, 0xFFFFF4FB),
	GRADIENT("Farbverlauf", 0xFF1B1E5A, 0xFFFF9E7A, 0xFFFFE3B0),
	HD_NEBULA("HD Sternennebel", 0xFF261B32, 0xFF413441, 0xFFE86A8C, "nebula"),
	HD_MILKY_WAY("HD Milchstraße", 0xFF04060C, 0xFF3A4038, 0xFFFFD9A2, "milky_way"),
	HD_SUNSET("HD Abendrot", 0xFF5F2836, 0xFFBA7D54, 0xFFFFC070, "sunset"),
	HD_GIANT("HD Ringplanet", 0xFF080616, 0xFF1E1026, 0xFFF0CFA0, "giant"),
	HD_NORTH("HD Nordlicht", 0xFF0D071A, 0xFF0E212D, 0xFF3BFFB0, "north"),
	HD_SUMMER("HD Sommerhimmel", 0xFF4E80CF, 0xFFDADFE3, 0xFFFFF6DD, "summer"),
	HD_EARTH("HD Erdaufgang", 0xFF03040C, 0xFF8C8A8C, 0xFF7FC4FF, "earth"),
	HD_ROSE("HD Rosa Abend", 0xFF2A2468, 0xFFE8A6A0, 0xFFFFC8D8, "rose"),
	HD_BLOOD("HD Blutmond", 0xFF1A0810, 0xFF6E1418, 0xFFFF6A4A, "blood");

	private final String title;
	private final int top;
	private final int horizon;
	private final int accent;
	private final String picture;

	SkyStyle(String title, int top, int horizon, int accent) {
		this(title, top, horizon, accent, null);
	}

	SkyStyle(String title, int top, int horizon, int accent, String picture) {
		this.picture = picture;
		this.title = title;
		this.top = top;
		this.horizon = horizon;
		this.accent = accent;
	}

	/** All names, the large pictures first. */
	public static String[] titles() {
		return Arrays.stream(values()).sorted(Comparator.comparing(style -> style.picture == null)).map(SkyStyle::title).toArray(String[]::new);
	}

	public static SkyStyle of(String title) {
		return Arrays.stream(values()).filter(style -> style.title.equals(title)).findFirst().orElse(NEBULA);
	}

	/** Name of the picture, or null if a shader paints this sky. */
	public String picture() {
		return picture;
	}

	/** Skies with a sun, a moon or a planet at a fixed place, which must not wander. */
	public boolean stands() {
		return isBright() || this == HD_EARTH || this == HD_BLOOD;
	}

	/** Skies of the day, whose colors stay light. */
	public boolean isBright() {
		return this == DREAM || this == GRADIENT || this == HD_SUMMER || this == HD_SUNSET || this == HD_ROSE;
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
