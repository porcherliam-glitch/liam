package de.novaclient.feature.player;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class AutoDisconnectModule extends Module {
	private final NumberSetting health = number("health", "Unter Leben", 6, 1, 19, 1);

	public AutoDisconnectModule() {
		super("auto_disconnect", "AutoDisconnect", Category.PLAYER, "Verlässt den Server, wenn du fast tot bist.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.player.getHealth() > 0 && client.player.getHealth() < health.asInt() && !client.player.isCreative()) {
			// Switch off first, otherwise rejoining would throw you out again.
			setEnabled(false);
			client.getConnection().getConnection().disconnect(Component.literal("AutoDisconnect: wenig Leben"));
		}
	}
}
