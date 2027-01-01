package de.novaclient.feature.player;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

public final class AutoDisconnectModule extends Module {
	private final NumberSetting health = number("health", "Unter Leben", 6, 1, 19, 1);

	private final BoolSetting totems = bool("totems", "Erst wenn kein Totem mehr da ist", false);
	private final BoolSetting players = bool("players", "Auch, wenn ein Fremder näher kommt", false);
	private final NumberSetting range = number("range", "Fremder näher als (Blöcke)", 20, 4, 100, 2);

	public AutoDisconnectModule() {
		super("auto_disconnect", "AutoDisconnect", Category.PLAYER, "Verlässt den Server, wenn du fast tot bist.");
		range.showIf(players::on);
	}

	@Override
	public void onTick(Minecraft client) {
		boolean low = client.player.getHealth() > 0 && client.player.getHealth() < health.asInt() && !(totems.on() && Hotbar.count(client, Items.TOTEM_OF_UNDYING) > 0);
		boolean stranger = players.on() && client.level.players().stream()
				.anyMatch(other -> other != client.player && other.getId() >= 0 && !Targets.isFriend(other) && other.distanceTo(client.player) < range.get());
		if ((low || stranger) && !client.player.isCreative()) {
			// Switch off first, otherwise rejoining would throw you out again.
			setEnabled(false);
			client.getConnection().getConnection().disconnect(Component.literal(stranger ? "AutoDisconnect: ein Fremder war in der Nähe" : "AutoDisconnect: wenig Leben"));
		}
	}
}
