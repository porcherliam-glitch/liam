package de.novaclient.feature.misc;

import de.novaclient.fx.MusicPlayer;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;

public final class BassBoosterModule extends Module {
	private final NumberSetting strength = number("strength", "Bass (%)", 50, 0, 100, 5);
	private final NumberSetting border = number("border", "Bass bis (Hz)", 180, 60, 600, 10);
	private final NumberSetting middle = number("middle", "Stimmen und Mitten (%)", 0, 0, 100, 5);
	private final NumberSetting high = number("high", "Höhen (%)", 0, 0, 100, 5);
	private final NumberSetting kick = number("kick", "Bild wippt im Takt der Musik (%)", 30, 0, 100, 10);

	public BassBoosterModule() {
		super("bass_booster", "Bass Booster", Category.MISC, "Equalizer für alle Geräusche und die Musik: mehr Bass, Mitten oder Höhen, und das Bild wippt im Takt.");
	}

	/** Amplification of low tones, at most what OpenAL allows. */
	public float gain() {
		return 1 + 6.9F * strength.asFloat() / 100;
	}

	/** The highest tone that still counts as bass. */
	public float border() {
		return border.asFloat();
	}

	/** Middle tones come directly as well, so the smallest value adds almost nothing. */
	public float middle() {
		return 0.126F + 4 * middle.asFloat() / 100;
	}

	public float high() {
		return 0.126F + 4 * high.asFloat() / 100;
	}

	/** How much nearer the picture comes at this moment. */
	public float zoom() {
		return isEnabled() && kick.get() > 0 && MusicPlayer.isPlaying() ? 1 - 0.035F * kick.asFloat() / 100 * MusicPlayer.pulse() : 1;
	}
}
