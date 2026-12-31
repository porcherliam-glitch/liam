package de.liamclient.player;

import de.liamclient.mixin.MultiPlayerGameModeAccessor;
import de.liamclient.module.Category;
import de.liamclient.module.Module;
import net.minecraft.client.Minecraft;

public final class NoBreakDelayModule extends Module {
	public NoBreakDelayModule() {
		super("no_break_delay", "No Break Delay", Category.PLAYER, "Keine Pause zwischen zwei abgebauten Blöcken.");
	}

	@Override
	public void onTick(Minecraft client) {
		((MultiPlayerGameModeAccessor) client.gameMode).liamclient$setDestroyDelay(0);
	}
}
