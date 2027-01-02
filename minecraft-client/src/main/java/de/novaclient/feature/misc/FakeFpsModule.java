package de.novaclient.feature.misc;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;

/** A joke: the FPS display shows more than there is. */
public final class FakeFpsModule extends Module {
	private final ModeSetting way = mode("way", "Art", "Ein Vielfaches", "Fester Wert mit Schwankung", "Unendlich (9999)");
	private final NumberSetting factor = number("factor", "Mal so viele FPS", 3, 2, 20, 1);
	private final NumberSetting value = number("value", "So viele FPS", 1200, 60, 5000, 20);
	private final NumberSetting wobble = number("wobble", "Schwankung (%)", 4, 0, 30, 1);

	public FakeFpsModule() {
		super("fake_fps", "Fake FPS", Category.MISC, "Spaß-Modul: die FPS-Anzeige zeigt ein Vielfaches, einen festen Wert oder 9999 an.");
		factor.showIf(() -> way.index() == 0);
		value.showIf(() -> way.index() == 1);
		wobble.showIf(() -> way.index() == 1);
	}

	public int change(int fps) {
		if (!isEnabled()) {
			return fps;
		}
		// Several slow waves together look like a real computer at work
		double time = AnimationManager.time();
		double wave = (Math.sin(time * 1.7) + Math.sin(time * 3.9 + 1) * 0.6 + Math.sin(time * 0.6 + 2)) / 2.6;
		return switch (way.index()) {
			case 1 -> (int) Math.round(value.get() * (1 + wave * wobble.get() / 100));
			case 2 -> 9999;
			default -> fps * factor.asInt();
		};
	}
}
