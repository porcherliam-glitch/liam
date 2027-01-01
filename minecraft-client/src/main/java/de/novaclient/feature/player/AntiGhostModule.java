package de.novaclient.feature.player;

import de.novaclient.module.Category;
import de.novaclient.module.OneShotModule;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Miner;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.world.level.block.state.BlockState;

/** Asks the server what the blocks around you really are, in case your picture of the world is wrong. */
public final class AntiGhostModule extends OneShotModule {
	private static final int RADIUS = 4;

	public AntiGhostModule() {
		super("anti_ghost", "Anti Ghost", Category.PLAYER, "Eigene Taste: entfernt Geisterblöcke um dich herum.");
	}

	@Override
	protected boolean step(Minecraft client, int step) {
		BlockPos center = client.player.blockPosition();
		BlockPos last = center;
		// Starting to dig the next block makes the server send the truth about the one before.
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, -RADIUS, -RADIUS), center.offset(RADIUS, RADIUS, RADIUS))) {
			BlockState state = client.level.getBlockState(pos);
			boolean instant = !state.isAir() && state.getDestroyProgress(client.player, client.level, pos) >= 1;
			if (!instant && Miner.inReach(client, pos)) {
				last = pos.immutable();
				client.player.connection.send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, last, Direction.UP));
			}
		}
		client.player.connection.send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK, last, Direction.UP));
		Toasts.success(name(), "Blöcke neu geladen");
		return false;
	}
}
