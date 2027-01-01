package de.novaclient.feature.render;

import de.novaclient.feature.world.SkyColors;
import de.novaclient.fx.GroundPainter;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;

/** Soft shadows in corners and rays of sunlight, as in a shader pack. */
public final class ShaderLightModule extends Module {
	private final NumberSetting corners = number("corners", "Schatten in Ecken (%)", 90, 0, 150, 5);
	private final NumberSetting radius = number("radius", "Breite der Schatten", 0.9, 0.3, 2.5, 0.1);
	private final NumberSetting rays = number("rays", "Sonnenstrahlen (%)", 90, 0, 200, 10);

	public ShaderLightModule() {
		super("shader_light", "Shader Light", Category.RENDER, "Weiche Schatten in Ecken und Sonnenstrahlen wie bei Shadern.");
	}

	public void draw() {
		GroundPainter.shade(corners.asFloat() / 100, radius.asFloat(), rays.asFloat() / 100 * 1.5F, SkyColors.sun(), SkyColors.sunColor());
	}
}
