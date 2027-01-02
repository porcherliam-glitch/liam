package de.novaclient.feature.cosmetic;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.SoundFx;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;

public final class HitSoundsModule extends Module {
	private static final String[] FILES = {"click", "bell", "glass", "bubble", "laser", "coin", "bass", "punch", "pling", "crystal", "slash", "clang", "zap", "ice", "heavy",
			"sub", "snare", "marker", "synth", "katana"};
	private static final String[] KILLS = {"kill", "kills.gong", "kills.boom", "kills.level", "kills.soul"};

	private final ModeSetting sound = mode("sound", "Treffer", "Klick", "Glocke", "Glas", "Blase", "Laser", "Münze", "Bass", "Schlag", "Pling", "Kristall",
			"Schnitt", "Stahl auf Stahl", "Stromschlag", "Eis", "Wucht", "Tiefbass", "Snare", "Hitmarker", "Synthesizer", "Katana");
	private final ModeSetting other = mode("critical_sound", "Kritischer Treffer", "Derselbe Ton", "Schnitt", "Stahl auf Stahl", "Stromschlag", "Wucht", "Glas");
	private final NumberSetting pitch = number("pitch", "Tonhöhe (%)", 100, 50, 200, 5);
	private final NumberSetting volume = number("volume", "Lautstärke (%)", 70, 5, 100, 5);
	private final BoolSetting vary = bool("vary", "Tonhöhe leicht ändern", true);
	private final BoolSetting critical = bool("critical", "Kritische Treffer höher", true);
	private final BoolSetting kill = bool("kill", "Eigener Ton bei einem Kill", true);
	private final ModeSetting killSound = mode("kill_sound", "Ton beim Kill", "Glocken", "Gong", "Explosion", "Level geschafft", "Seele");

	public HitSoundsModule() {
		super("hit_sounds", "Hit Sounds", Category.COSMETICS, "Zwanzig Treffer-Töne und fünf Kill-Töne (nur für dich).");
		killSound.showIf(kill::on);
	}

	public void onHit(boolean wasCritical) {
		if (isEnabled()) {
			float tone = pitch.asFloat() / 100 * (vary.on() ? 0.95F + ThreadLocalRandom.current().nextFloat() * 0.1F : 1);
			boolean own = wasCritical && other.index() > 0;
			String file = own ? new String[] {"slash", "clang", "zap", "heavy", "glass"}[other.index() - 1] : FILES[sound.index()];
			SoundFx.play("hit." + file, volume.asFloat() / 100, tone * (wasCritical && !own && critical.on() ? 1.25F : 1));
		}
	}

	public void onKill() {
		if (isEnabled() && kill.on()) {
			SoundFx.play(KILLS[killSound.index()], volume.asFloat() / 100, 1);
		}
	}
}
