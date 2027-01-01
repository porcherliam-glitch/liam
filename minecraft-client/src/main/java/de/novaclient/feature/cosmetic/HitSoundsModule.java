package de.novaclient.feature.cosmetic;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.SoundFx;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;

public final class HitSoundsModule extends Module {
	private static final String[] FILES = {"click", "bell", "glass", "bubble", "laser", "coin", "bass", "punch", "pling", "crystal"};

	private final ModeSetting sound = mode("sound", "Treffer", "Klick", "Glocke", "Glas", "Blase", "Laser", "Münze", "Bass", "Schlag", "Pling", "Kristall");
	private final NumberSetting volume = number("volume", "Lautstärke (%)", 70, 5, 100, 5);
	private final BoolSetting vary = bool("vary", "Tonhöhe leicht ändern", true);
	private final BoolSetting critical = bool("critical", "Kritische Treffer höher", true);
	private final BoolSetting kill = bool("kill", "Eigener Ton bei einem Kill", true);

	public HitSoundsModule() {
		super("hit_sounds", "Hit Sounds", Category.COSMETICS, "Eigene Töne bei Treffern und Kills (nur für dich).");
	}

	public void onHit(boolean wasCritical) {
		if (isEnabled()) {
			float pitch = vary.on() ? 0.95F + ThreadLocalRandom.current().nextFloat() * 0.1F : 1;
			SoundFx.play("hit." + FILES[sound.index()], volume.asFloat() / 100, pitch * (wasCritical && critical.on() ? 1.25F : 1));
		}
	}

	public void onKill() {
		if (isEnabled() && kill.on()) {
			SoundFx.play("kill", volume.asFloat() / 100, 1);
		}
	}
}
