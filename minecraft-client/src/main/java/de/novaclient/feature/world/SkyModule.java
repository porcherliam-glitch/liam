package de.novaclient.feature.world;

import java.util.Arrays;

import de.novaclient.fx.SkyPainter;
import de.novaclient.fx.SkyStyle;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import org.joml.Vector3f;

/** Replaces the sky of the game. */
public final class SkyModule extends Module {
	private final ModeSetting style = mode("style", "Himmel", Arrays.stream(SkyStyle.values()).map(SkyStyle::title).toArray(String[]::new));
	private final ModeSetting colors = mode("colors", "Farben", "Passend", "Vom Theme", "Eigene");
	private final ColorSetting ownTop = color("top", "Eigene Farbe oben", 0xFF1B1E5A, false);
	private final ColorSetting ownHorizon = color("horizon", "Eigene Farbe am Horizont", 0xFFFF9E7A, false);
	private final ColorSetting ownAccent = color("accent", "Eigene Leuchtfarbe", 0xFFFFE3B0, false);
	private final NumberSetting stars = number("stars", "Sterne (%)", 100, 0, 200, 10);
	private final NumberSetting brightness = number("brightness", "Helligkeit (%)", 100, 30, 160, 5);
	private final NumberSetting speed = number("speed", "Tempo (%)", 100, 0, 400, 10);
	private final ModeSetting quality = mode("quality", "Qualität", "Hoch", "Mittel", "Niedrig");
	private final BoolSetting fog = bool("fog", "Nebel an den Himmel anpassen", true);
	private final BoolSetting noClouds = bool("no_clouds", "Wolken ausblenden", true);

	public SkyModule() {
		super("sky", "CustomSky", Category.WORLD, "Eigener Himmel: Nebel, Polarlicht, Galaxie, Schwarzes Loch und mehr.");
	}

	private SkyStyle style() {
		return SkyStyle.values()[style.index()];
	}

	/** Color right above you. */
	public int top() {
		return switch (colors.index()) {
			case 1 -> Colors.mix(0xFF04040A, ThemeManager.primary(), style().ordinal() >= SkyStyle.DREAM.ordinal() ? 0.55F : 0.10F);
			case 2 -> ownTop.argb();
			default -> style().top();
		};
	}

	private int horizon() {
		return switch (colors.index()) {
			case 1 -> Colors.mix(0xFF06060E, ThemeManager.secondary(), style().ordinal() >= SkyStyle.DREAM.ordinal() ? 0.75F : 0.28F);
			case 2 -> ownHorizon.argb();
			default -> style().horizon();
		};
	}

	private int accent() {
		return switch (colors.index()) {
			case 1 -> Colors.mix(ThemeManager.primary(), 0xFFFFFFFF, style() == SkyStyle.DREAM ? 0.6F : 0);
			case 2 -> ownAccent.argb();
			default -> style().accent();
		};
	}

	public void draw() {
		int detail = quality.is("Hoch") ? 5 : quality.is("Mittel") ? 4 : 3;
		SkyPainter.draw(style(), top(), horizon(), accent(), speed.asFloat() / 100, brightness.asFloat() / 100, detail, stars.asFloat() / 100, quality.is("Niedrig"));
	}

	/** Direction of the brightest place in the sky, or null if there is none. */
	public Vector3f sun() {
		return switch (style()) {
			case RETRO_SUN -> new Vector3f(0, 0.17F, -1).normalize();
			case GRADIENT -> new Vector3f(0, 0.10F, -1).normalize();
			case BLACK_HOLE -> new Vector3f(0.25F, 0.48F, -1).normalize();
			case DREAM -> new Vector3f(0.6F, 0.35F, -0.7F).normalize();
			default -> null;
		};
	}

	public int sunColor() {
		return accent();
	}

	public boolean changesFog() {
		return isEnabled() && fog.on();
	}

	/** Exactly the color of the sky at the horizon, so that distant blocks melt into it. */
	public int fogColor() {
		return SkyPainter.atHorizon(horizon(), brightness.asFloat() / 100);
	}

	public boolean hidesClouds() {
		return isEnabled() && noClouds.on();
	}
}
