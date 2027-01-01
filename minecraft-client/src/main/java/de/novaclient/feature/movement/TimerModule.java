package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;

/** Lets time pass faster or slower for you. The timer mixin reads the factor. */
public final class TimerModule extends Module {
	private final NumberSetting factor = number("factor", "Tempo", 1.2, 0.2, 5, 0.1);

	public TimerModule() {
		super("timer", "Timer", Category.MOVEMENT, "Das Spiel läuft für dich schneller oder langsamer.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	public float factor() {
		return isEnabled() ? factor.asFloat() : 1;
	}
}
