package de.novaclient.feature.world;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.renderer.fog.FogData;

/** Colored fog, or none at all. The fog mixin asks this module. */
public final class FogModule extends Module {
	private final ModeSetting type = mode("type", "Art", "Farbiger Nebel", "Kein Nebel");
	private final NumberSetting distance = number("distance", "Sichtweite im Nebel (Blöcke)", 70, 10, 250, 5);
	private final NumberSetting softness = number("softness", "Weicher Übergang (%)", 80, 10, 100, 5);
	private final ThemedColor color = themedColor();

	public FogModule() {
		super("fog", "Custom Fog", Category.WORLD, "Farbiger Nebel in der Ferne oder gar keiner.");
	}

	public boolean changesColor() {
		return isEnabled() && type.index() == 0;
	}

	public int color() {
		// The pure accent color would be too loud for half of the picture.
		return color.followsTheme().on() ? Colors.mix(color.argb(), 0xFFAEB8D8, 0.45F) : color.own().argb();
	}

	public void change(FogData fog) {
		if (type.index() == 0) {
			float end = distance.asFloat();
			fog.environmentalEnd = end;
			fog.environmentalStart = end * (1 - softness.asFloat() / 100);
			// The sky disappears in the fog too.
			fog.skyEnd = end;
			fog.cloudEnd = end;
		} else {
			fog.environmentalStart = fog.renderDistanceStart = 1_000_000;
			fog.environmentalEnd = fog.renderDistanceEnd = 1_000_100;
		}
	}
}
