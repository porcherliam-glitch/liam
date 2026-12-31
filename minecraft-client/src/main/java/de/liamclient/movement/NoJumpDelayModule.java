package de.liamclient.movement;

import de.liamclient.mixin.LivingEntityAccessor;
import de.liamclient.module.Category;
import de.liamclient.module.Module;
import net.minecraft.client.Minecraft;

public final class NoJumpDelayModule extends Module {
	public NoJumpDelayModule() {
		super("no_jump_delay", "No Jump Delay", Category.MOVEMENT, "Springt sofort wieder, ohne kurze Pause.");
	}

	@Override
	public void onTick(Minecraft client) {
		((LivingEntityAccessor) client.player).liamclient$setNoJumpDelay(0);
	}
}
