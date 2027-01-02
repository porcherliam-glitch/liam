package de.novaclient.feature.world;

import java.util.List;

import de.novaclient.fx.GroundPainter;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.Setting;

public final class RealisticWaterModule extends Module {
	/** Waves, mirror, glow of plankton and color of every preset. */
	private static final float[][] PRESETS = {{}, {0.45F, 0.95F, 0}, {1.20F, 1.05F, 0}, {0.18F, 1.15F, 0}, {0.55F, 1.0F, 1.3F}, {0.9F, 0.7F, 0}};
	private static final int[] COLORS = {0, 0xFF22D3C8, 0xFF1C5C8E, 0xFF3A8C96, 0xFF2FB8FF, 0xFF4C5A3A};
	private final ModeSetting preset = mode("preset", "Gewässer", "Eigene Werte", "Karibik", "Offenes Meer", "Ruhiger Bergsee", "Leuchtende Bucht", "Sumpf");
	private final NumberSetting waves = number("waves", "Wellen (%)", 60, 0, 150, 5);
	private final NumberSetting gloss = number("gloss", "Spiegelung (%)", 100, 0, 120, 5);
	private final NumberSetting plankton = number("plankton", "Leuchtendes Plankton (%)", 0, 0, 200, 10);
	private final ColorSetting color = color("color", "Farbe", 0xFF3FA8C8, false);

	public RealisticWaterModule() {
		super("realistic_water", "Realistic Water", Category.WORLD, "Wasser mit Wellen, echten Spiegelungen, Tiefe, Schaum am Ufer und leuchtendem Plankton, dazu fünf fertige Gewässer.");
		for (Setting<?> setting : List.of(waves, gloss, plankton, color)) {
			setting.showIf(() -> preset.index() == 0);
		}
	}

	public void draw() {
		int index = preset.index();
		float[] values = index == 0 ? new float[] {waves.asFloat() / 100, gloss.asFloat() / 100, plankton.asFloat() / 100} : PRESETS[index];
		GroundPainter.water(values[0], values[1], values[2], index == 0 ? color.argb() : COLORS[index], SkyColors.horizon(), SkyColors.top(), SkyColors.sun(), SkyColors.sunColor());
	}
}
