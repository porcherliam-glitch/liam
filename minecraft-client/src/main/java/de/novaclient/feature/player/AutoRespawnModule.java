package de.novaclient.feature.player;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;

public final class AutoRespawnModule extends Module {
	public AutoRespawnModule() {
		super("auto_respawn", "AutoRespawn", Category.PLAYER, "Nach dem Tod sofort wieder einsteigen.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen instanceof DeathScreen) {
			client.player.respawn();
			client.setScreen(null);
		}
	}
}
