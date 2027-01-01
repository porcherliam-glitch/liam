package de.novaclient.feature.world;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;

/** Another weather on your screen. The mixin of the world asks this module. */
public final class WeatherChangerModule extends Module {
	private final ModeSetting weather = mode("weather", "Wetter", "Regen", "Gewitter", "Klar");

	public WeatherChangerModule() {
		super("weather_changer", "WeatherChanger", Category.WORLD, "Regen, Gewitter oder klarer Himmel, nur für dich.");
	}

	public float rain(float original) {
		return !isEnabled() ? original : weather.index() == 2 ? 0 : 1;
	}

	public float thunder(float original) {
		return !isEnabled() ? original : weather.index() == 1 ? 1 : 0;
	}
}
