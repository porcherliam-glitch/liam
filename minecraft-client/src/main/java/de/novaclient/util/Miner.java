package de.novaclient.util;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Digs blocks for modules. The game itself would start over in every tick because no mouse button is held. */
public final class Miner {
	private static int keep;

	private Miner() {
	}

	public static void tick() {
		if (keep > 0) {
			keep--;
		}
	}

	/** True while a module digs: the mixin of the game mode keeps the progress. */
	public static boolean isDigging() {
		return keep > 0;
	}

	public static void dig(Minecraft client, BlockPos pos, Direction side) {
		keep = 2;
		client.gameMode.continueDestroyBlock(pos, side);
		client.player.swing(InteractionHand.MAIN_HAND);
	}

	public static void dig(Minecraft client, BlockPos pos) {
		dig(client, pos, Direction.getApproximateNearest(client.player.getEyePosition().subtract(Vec3.atCenterOf(pos))));
	}

	public static boolean inReach(Minecraft client, BlockPos pos) {
		return client.player.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) <= client.player.blockInteractionRange();
	}

	public static boolean isSolid(Minecraft client, BlockPos pos) {
		return !client.level.getBlockState(pos).getCollisionShape(client.level, pos).isEmpty();
	}

	/** Lava directly next to a block would flow out. */
	public static boolean nextToLava(Minecraft client, BlockPos pos) {
		for (Direction direction : Direction.values()) {
			if (client.level.getFluidState(pos.relative(direction)).is(FluidTags.LAVA)) {
				return true;
			}
		}
		return client.level.getFluidState(pos).is(FluidTags.LAVA);
	}
}
