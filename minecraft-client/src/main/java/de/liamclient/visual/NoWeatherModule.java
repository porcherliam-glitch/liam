package de.liamclient.visual;

import de.liamclient.module.Category;
import de.liamclient.module.Module;

/** The weather mixin does the work. */
public final class NoWeatherModule extends Module {
	public NoWeatherModule() {
		super("no_weather", "NoWeather", Category.VISUAL, "Kein Regen und kein Gewitter (nur für dich).");
	}
}
