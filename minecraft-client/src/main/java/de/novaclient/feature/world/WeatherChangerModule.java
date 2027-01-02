package de.novaclient.feature.world;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.SoundFx;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;

/** Another weather on your screen. The mixin of the world asks this module. */
public final class WeatherChangerModule extends Module {
	private final ModeSetting weather = mode("weather", "Wetter", "Regen", "Gewitter", "Klar", "Schnee", "Schneesturm");
	private final NumberSetting strength = number("strength", "Stärke (%)", 100, 10, 100, 5);
	private final BoolSetting lightning = bool("lightning", "Blitze am Himmel", true);
	private final BoolSetting thunder = bool("thunder", "Mit Donner", true);
	private int next = 60;

	public WeatherChangerModule() {
		super("weather_changer", "WeatherChanger", Category.WORLD, "Regen, Gewitter mit Blitzen, Schnee, Schneesturm oder klarer Himmel, nur für dich.");
		strength.showIf(() -> weather.index() != 2);
		lightning.showIf(() -> weather.index() == 1);
		thunder.showIf(() -> weather.index() == 1 && lightning.on());
	}

	public float rain(float original) {
		return !isEnabled() ? original : weather.index() == 2 ? 0 : strength.asFloat() / 100;
	}

	public float thunder(float original) {
		return !isEnabled() ? original : weather.index() == 1 ? 1 : weather.index() == 4 ? 0.6F : 0;
	}

	/** True if everything that falls must be snow. */
	public boolean snows() {
		return isEnabled() && weather.index() >= 3;
	}

	/** True for rain in biomes where the game would only let it snow or stay dry. */
	public boolean rainsEverywhere() {
		return isEnabled() && weather.index() < 2;
	}

	@Override
	public void onTick(Minecraft client) {
		if (weather.index() != 1 || !lightning.on() || --next > 0) {
			return;
		}
		ThreadLocalRandom random = ThreadLocalRandom.current();
		next = random.nextInt(50, 260);
		client.level.setSkyFlashTime(2);
		if (thunder.on()) {
			SoundFx.play("kills.boom", 0.22F + random.nextFloat() * 0.18F, 0.5F + random.nextFloat() * 0.25F);
		}
	}
}
