package de.novaclient.feature.movement;

import de.novaclient.fx.Combat;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;

/** Lets time pass faster or slower for you. The timer mixin reads the factor. */
public final class TimerModule extends Module {
	private final NumberSetting factor = number("factor", "Tempo", 1.2, 0.2, 5, 0.1);

	private final ModeSetting when = mode("when", "Wann", "Immer", "Nur beim Laufen", "Nur im Kampf", "Nur in der Luft", "Nur beim Essen und Trinken");
	private final BoolSetting pulse = bool("pulse", "Im Wechsel schnell und normal", false);
	private final NumberSetting fast = number("fast", "Schnell für (Ticks)", 10, 2, 60, 1);
	private final NumberSetting rest = number("rest", "Normal für (Ticks)", 10, 2, 60, 1);

	public TimerModule() {
		super("timer", "Timer", Category.RAGE, "Das Spiel läuft für dich schneller oder langsamer, auch im Wechsel oder nur beim Essen.");
		fast.showIf(pulse::on);
		rest.showIf(pulse::on);
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	public float factor() {
		Minecraft client = Minecraft.getInstance();
		if (!isEnabled() || client.player == null || when.index() == 1 && client.player.input.getMoveVector().lengthSquared() == 0 || when.index() == 2 && Combat.target() == null) {
			return 1;
		}
		if (when.index() == 3 && client.player.onGround() || when.index() == 4 && !client.player.isUsingItem()) {
			return 1;
		}
		if (pulse.on() && client.player.tickCount % (fast.asInt() + rest.asInt()) >= fast.asInt()) {
			return 1;
		}
		return factor.asFloat();
	}
}
