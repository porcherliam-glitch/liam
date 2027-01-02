package de.novaclient.feature.world;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;

/** The weather mixin does the work. */
public final class NoWeatherModule extends Module {
	private final BoolSetting rain = bool("rain", "Regen und Schnee", true);
	private final BoolSetting thunder = bool("thunder", "Gewitter (dunkler Himmel)", true);
	private final BoolSetting sound = bool("sound", "Geräusche von Regen und Donner", true);
	private final BoolSetting flashes = bool("flashes", "Aufleuchten durch Blitze", true);

	public NoWeatherModule() {
		super("no_weather", "NoWeather", Category.WORLD, "Kein Regen, kein Gewitter, kein Donner und keine Blitze (nur für dich).");
	}

	public boolean rain() {
		return isEnabled() && rain.on();
	}

	public boolean thunder() {
		return isEnabled() && thunder.on();
	}

	public boolean flashes() {
		return isEnabled() && flashes.on();
	}

	/** True for sounds that nobody wants to hear. */
	public boolean silences(String sound) {
		return isEnabled() && this.sound.on() && (sound.startsWith("weather.") || sound.contains("lightning_bolt"));
	}
}
