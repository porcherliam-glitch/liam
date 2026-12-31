package de.liamclient.player;

import de.liamclient.mixin.MinecraftAccessor;
import de.liamclient.module.Category;
import de.liamclient.module.Module;
import net.minecraft.client.Minecraft;

public final class FastUseModule extends Module {
	public FastUseModule() {
		super("fast_use", "Fast Use", Category.PLAYER, "Blöcke setzen und Items benutzen ohne Pause.");
	}

	@Override
	public void onTick(Minecraft client) {
		((MinecraftAccessor) client).liamclient$setRightClickDelay(0);
	}
}
