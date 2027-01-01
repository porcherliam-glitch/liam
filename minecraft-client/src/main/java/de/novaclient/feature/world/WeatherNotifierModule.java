package de.novaclient.feature.world;

import de.novaclient.fx.SoundFx;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.ui.component.Toasts;
import net.minecraft.client.Minecraft;

public final class WeatherNotifierModule extends Module {
	private final BoolSetting sound = bool("sound", "Mit Ton", false);
	private final BoolSetting thunder = bool("thunder", "Nur bei Gewitter", false);
	private String last;

	public WeatherNotifierModule() {
		super("weather_notifier", "WeatherNotifier", Category.WORLD, "Meldet, wenn es anfängt oder aufhört zu regnen oder zu gewittern.");
	}

	@Override
	protected void onEnable(Minecraft client) {
		last = null;
	}

	/** For the test. */
	public String last() {
		return last;
	}

	@Override
	public void onTick(Minecraft client) {
		String now = client.level.isThundering() ? "Gewitter" : client.level.isRaining() ? "Regen" : "Klar";
		if (last != null && !last.equals(now) && (!thunder.on() || now.equals("Gewitter") || last.equals("Gewitter"))) {
			if (sound.on()) {
				SoundFx.menu("on");
			}
			Toasts.success(name(), now.equals("Klar") ? "Das Wetter ist wieder klar" : now + " beginnt");
		}
		last = now;
	}
}
