package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import net.minecraft.client.Minecraft;

/**
 * Holds the sprint key for you. The game still decides whether you may sprint (hunger,
 * sneaking, ...), so it behaves exactly like holding the key yourself.
 */
public final class AutoSprintModule extends Module {
	public AutoSprintModule() {
		super("auto_sprint", "Auto Sprint", Category.MOVEMENT, "Du sprintest immer, ohne Taste.");
	}

	@Override
	public void onTick(Minecraft client) {
		// With the vanilla "toggle sprint" setting a key press would flip it every tick.
		if (!client.options.toggleSprint().get()) {
			client.options.keySprint.setDown(true);
		}
	}

	@Override
	protected void onDisable(Minecraft client) {
		if (client.options != null && !client.options.toggleSprint().get()) {
			client.options.keySprint.setDown(false);
		}
	}
}
