package de.novaclient.ui.theme;

import de.novaclient.config.ClientSettings;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;

/** All colors of the interface. Changing the theme fades over softly. */
public final class ThemeManager {
	public static final int TEXT = 0xFFF2F1FA;
	public static final int MUTED = 0xFF9295A8;
	public static final int FAINT = 0xFF656879;
	public static final int SUCCESS = 0xFF54D6A0;
	public static final int ERROR = 0xFFFF647C;
	public static final int WARNING = 0xFFFFC25C;
	/** Hairlines and soft surfaces on top of any background. */
	public static final int LINE = 0x12FFFFFF;
	public static final int LINE_STRONG = 0x24FFFFFF;
	public static final int SURFACE = 0x09FFFFFF;
	public static final int SURFACE_HOVER = 0x12FFFFFF;

	private static int primary = 0xFF9565FF;
	private static int secondary = 0xFF537DFF;
	private static int background = 0xFF090A10;
	private static int fromPrimary = primary;
	private static int fromSecondary = secondary;
	private static int fromBackground = background;
	private static int toPrimary = primary;
	private static int toSecondary = secondary;
	private static int toBackground = background;
	private static final Anim FADE = new Anim(1);

	private ThemeManager() {
	}

	/** Called once per frame. */
	public static void update() {
		ClientSettings settings = ClientSettings.INSTANCE;
		if (settings.primary() != toPrimary || settings.secondary() != toSecondary || settings.background() != toBackground) {
			fromPrimary = primary;
			fromSecondary = secondary;
			fromBackground = background;
			toPrimary = settings.primary();
			toSecondary = settings.secondary();
			toBackground = settings.background();
			FADE.set(0);
		}
		float progress = FADE.to(1, Anim.NORMAL);
		primary = Colors.mix(fromPrimary, toPrimary, progress);
		secondary = Colors.mix(fromSecondary, toSecondary, progress);
		background = Colors.mix(fromBackground, toBackground, progress);
	}

	public static int primary() {
		return primary;
	}

	public static int secondary() {
		return secondary;
	}

	/** Main background, #090A10 in the Nova theme. */
	public static int background() {
		return background;
	}

	/** Secondary background, #10121C in the Nova theme. */
	public static int raised() {
		return Colors.shift(background, 7, 8, 12);
	}

	/** Panels and cards, #171A27 in the Nova theme. */
	public static int panel() {
		return Colors.shift(background, 14, 16, 23);
	}

	/**
	 * The accent gradient from the first (0) to the second accent color (1). It drifts gently, but the
	 * first color always leads.
	 */
	public static int accent(float offset) {
		float drift = AnimationManager.enabled() ? 0.11F * (float) Math.sin(AnimationManager.time() * 0.9F + offset * 2) : 0;
		return Colors.mix(primary, secondary, 0.11F + 0.78F * offset + drift);
	}

	/** Endless waves between both accent colors, for lists. */
	public static int accentWave(float phase) {
		float time = AnimationManager.enabled() ? AnimationManager.time() * 0.9F : 0;
		return Colors.mix(primary, secondary, 0.5F + 0.5F * (float) Math.sin(time + phase));
	}

	/** Readable color on top of the accent color. */
	public static int onAccent() {
		return Colors.luminance(primary) > 0.72F ? 0xFF14151B : 0xFFFFFFFF;
	}

	public static float radius() {
		return ClientSettings.INSTANCE.cornerRadius();
	}
}
