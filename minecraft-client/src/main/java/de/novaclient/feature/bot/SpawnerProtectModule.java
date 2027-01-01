package de.novaclient.feature.bot;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Miner;
import de.novaclient.util.Targets;
import de.novaclient.util.Work;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;

/** Takes your spawners down when a stranger comes near. */
public final class SpawnerProtectModule extends Module {
	private final NumberSetting range = number("range", "Fremde näher als", 32, 8, 100, 4);
	private final BoolSetting leave = bool("leave", "Danach den Server verlassen", true);
	private boolean alarm;

	public SpawnerProtectModule() {
		super("spawner_protect", "SpawnerProtect", Category.BOTS, "Baut deine Spawner ab, sobald ein Fremder kommt, und loggt aus.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		alarm = false;
	}

	@Override
	public void onTick(Minecraft client) {
		if (!alarm) {
			for (Player player : client.level.players()) {
				// Negative numbers are figures of this client, which are not real.
				if (player != client.player && player.getId() >= 0 && !Targets.isFriend(player) && player.distanceTo(client.player) < range.get()) {
					alarm = true;
					Toasts.error(name(), player.getGameProfile().name() + " ist in der Nähe");
				}
			}
			return;
		}
		BlockPos center = client.player.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-5, -5, -5), center.offset(5, 5, 5))) {
			if (client.level.getBlockState(pos).is(Blocks.SPAWNER) && Miner.inReach(client, pos)) {
				Work.mine(client, pos.immutable(), 80);
				return;
			}
		}
		setEnabled(false);
		if (leave.on()) {
			client.getConnection().getConnection().disconnect(Component.literal("SpawnerProtect: ein Fremder war in der Nähe"));
		}
	}
}
