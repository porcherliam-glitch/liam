package de.novaclient.feature.render;

import de.novaclient.fx.ScreenLook;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;

/** Changes the finished picture: light, colors and contrast. */
public final class PictureModule extends Module {
	private final ModeSetting look = mode("look", "Look", "Eigene Werte", "Kino", "Kräftig", "Traum", "Kalt", "Schwarz-Weiß");
	private final NumberSetting bloom = number("bloom", "Leuchten (%)", 45, 0, 150, 5);
	private final NumberSetting saturation = number("saturation", "Farbkraft (%)", 120, 0, 200, 5);
	private final NumberSetting contrast = number("contrast", "Kontrast (%)", 106, 70, 140, 2);
	private final NumberSetting vignette = number("vignette", "Dunkle Ränder (%)", 25, 0, 100, 5);
	private final NumberSetting warmth = number("warmth", "Wärme", 0, -10, 10, 1);
	private final NumberSetting tintAmount = number("tint_amount", "Einfärben (%)", 0, 0, 80, 5);
	private final ThemedColor tint = themedColor();

	public PictureModule() {
		super("picture", "Shader Look", Category.RENDER, "Leuchten, kräftige Farben und Kino-Look für das ganze Bild.");
	}

	public void draw() {
		switch (look.index()) {
			case 1 -> ScreenLook.grade(0.45F, 0.62F, 0.92F, 1.12F, 0.45F, 0.35F, 0, 0);
			case 2 -> ScreenLook.grade(0.50F, 0.60F, 1.45F, 1.08F, 0.15F, 0.10F, 0, 0);
			case 3 -> ScreenLook.grade(1.05F, 0.42F, 1.12F, 0.94F, 0.20F, 0.25F, 0, 0);
			case 4 -> ScreenLook.grade(0.40F, 0.62F, 0.88F, 1.08F, 0.35F, -0.90F, 0, 0);
			case 5 -> ScreenLook.grade(0.35F, 0.65F, 0, 1.16F, 0.45F, 0, 0, 0);
			default -> ScreenLook.grade(bloom.asFloat() / 100, 0.60F, saturation.asFloat() / 100, contrast.asFloat() / 100,
					vignette.asFloat() / 100, warmth.asFloat() / 10, tint.argb(), tintAmount.asFloat() / 100);
		}
	}
}
