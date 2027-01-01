package de.novaclient.feature.world;

import de.novaclient.fx.GroundPainter;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.NumberSetting;

public final class RealisticWaterModule extends Module {
	private final NumberSetting waves = number("waves", "Wellen (%)", 60, 0, 150, 5);
	private final NumberSetting gloss = number("gloss", "Spiegelung (%)", 100, 0, 120, 5);
	private final ColorSetting color = color("color", "Farbe", 0xFF3FA8C8, false);

	public RealisticWaterModule() {
		super("realistic_water", "Realistic Water", Category.WORLD, "Wasser mit Wellen, echten Spiegelungen, Tiefe und Schaum am Ufer.");
	}

	public void draw() {
		GroundPainter.water(waves.asFloat() / 100, gloss.asFloat() / 100, color.argb(), SkyColors.horizon(), SkyColors.top(), SkyColors.sun(), SkyColors.sunColor());
	}
}
