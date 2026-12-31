package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import net.minecraft.client.Minecraft;

/** Lets go of "forward" for a moment after a hit, which gives more knockback. */
public final class WTapModule extends Module {
	private int ticks;

	public WTapModule() {
		super("w_tap", "W-Tap", Category.COMBAT, "Mehr Rückstoß: lässt nach einem Treffer kurz W los.");
	}

	public void onAttack(Minecraft client) {
		if (isEnabled() && client.player.isSprinting()) {
			ticks = 2;
		}
	}

	/** Read by the input mixin. */
	public boolean releasesForward() {
		return isEnabled() && ticks > 0;
	}

	@Override
	public void alwaysTick(Minecraft client) {
		if (ticks > 0) {
			ticks--;
		}
	}
}
