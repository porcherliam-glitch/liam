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
	private final BoolSetting duration = bool("duration", "Sagen, wie lange es gedauert hat", true);
	private final BoolSetting hints = bool("hints", "Tipps dazu (Dreizack, schlafen)", true);
	private String last;
	private long since;

	public WeatherNotifierModule() {
		super("weather_notifier", "WeatherNotifier", Category.WORLD, "Meldet Regen und Gewitter, sagt, wie lange es gedauert hat, und gibt passende Tipps.");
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
			String text = now.equals("Klar") ? "Das Wetter ist wieder klar" : now + " beginnt";
			long seconds = (System.currentTimeMillis() - since) / 1000;
			if (now.equals("Klar") && duration.on() && since > 0) {
				text += seconds < 60 ? " (nach " + seconds + " Sekunden)" : " (nach " + seconds / 60 + " Minuten)";
			} else if (hints.on()) {
				text += now.equals("Gewitter") ? ". Jetzt kannst du auch am Tag schlafen" : now.equals("Regen") ? ". Ein Dreizack mit Sog fliegt jetzt" : "";
			}
			Toasts.success(name(), text);
		}
		if (last == null || !last.equals(now)) {
			since = last == null ? 0 : System.currentTimeMillis();
		}
		last = now;
	}
}
