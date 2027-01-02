package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.ui.input.KeyState;

/** When two opposite keys are held, the one pressed last wins. The input mixin asks this module. */
public final class NullMoveModule extends Module {
	private final ModeSetting who = mode("who", "Bei beiden Tasten zählt", "Die zuletzt gedrückte", "Die zuerst gedrückte");
	private final BoolSetting ahead = bool("ahead", "Auch für W und S", true);

	public NullMoveModule() {
		super("null_move", "Null Move", Category.MOVEMENT, "A und D zugleich: die zuletzt gedrückte Taste zählt.");
	}

	/** @return 1 if the first key counts, -1 for the second, 0 if they do not disturb each other */
	public int winner(int first, int second, boolean forwards) {
		if (!isEnabled() || forwards && !ahead.on() || !KeyState.isDown(first) || !KeyState.isDown(second)) {
			return 0;
		}
		return KeyState.isNewer(first, second) == (who.index() == 0) ? 1 : -1;
	}
}
