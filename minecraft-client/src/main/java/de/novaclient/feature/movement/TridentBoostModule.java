package de.novaclient.feature.movement;

import de.novaclient.fx.Marks;
import de.novaclient.fx.Sparkle;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.player.LocalPlayer;

/** Two mixins of the trident ask this module. */
public final class TridentBoostModule extends Module {
	private final BoolSetting dry = bool("dry", "Auch ohne Wasser und Regen", true);
	private final NumberSetting up = number("up", "Zusätzlich nach oben (%)", 0, 0, 200, 10);
	private final BoolSetting effect = bool("effect", "Wasserwirbel aus Licht", true);
	private final NumberSetting strength = number("strength", "Stärke (%)", 150, 50, 400, 10);

	public TridentBoostModule() {
		super("trident_boost", "Trident Boost", Category.MOVEMENT, "Dreizack mit Sog schleudert dich weiter, auch ohne Wasser.");
	}

	public boolean worksDry() {
		return isEnabled() && dry.on();
	}

	public double strength() {
		return isEnabled() ? strength.get() / 100 : 1;
	}

	/** Extra speed upwards. */
	public double up() {
		return isEnabled() ? up.get() / 100 * 0.6 : 0;
	}

	/** Called at the moment of the launch. */
	public void onLaunch(LocalPlayer player) {
		if (!isEnabled() || !effect.on()) {
			return;
		}
		Marks.arrival(player.position(), 0xFF3FB8FF, 1.4F);
		Sparkle.BUBBLES.kind(0xFF8FD8FF, 1.1F).burst(player.getX(), player.getY() + 0.9, player.getZ(), 26, 0.34);
	}
}
