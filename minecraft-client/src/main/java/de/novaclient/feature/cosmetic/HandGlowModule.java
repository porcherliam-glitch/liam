package de.novaclient.feature.cosmetic;

import de.novaclient.fx.Silhouettes;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;

/** Your own hand and the item in it, drawn as a glowing silhouette. */
public final class HandGlowModule extends Module {
	private final ModeSetting style = mode("style", "Muster", Silhouettes.STYLES);
	private final NumberSetting edge = number("edge", "Rand", 2, 0, 6, 0.5);
	private final NumberSetting light = number("light", "Leuchten (%)", 100, 0, 200, 10);
	private final NumberSetting fill = number("fill", "Füllung (%)", 55, 0, 100, 5);
	private final ThemedColor color = themedColor();

	public HandGlowModule() {
		super("hand_glow", "Hand Chams", Category.COSMETICS, "Deine Hand und dein Item leuchten, auch mit Muster.");
	}

	public void draw() {
		Silhouettes.drawHand(color.argb(), style.index(), edge, light, fill);
	}
}
