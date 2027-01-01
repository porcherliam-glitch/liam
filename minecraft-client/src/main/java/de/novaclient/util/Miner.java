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

	public static void dig(Minecraft client, BlockPos pos) {
		keep = 2;
		Vec3 way = client.player.getEyePosition().subtract(Vec3.atCenterOf(pos));
		client.gameMode.continueDestroyBlock(pos, Direction.getApproximateNearest(way));
		client.player.swing(InteractionHand.MAIN_HAND);
	}

	/** Takes the best tool of the hotbar first. */
	public static void digWithTool(Minecraft client, BlockPos pos) {
		BlockState state = client.level.getBlockState(pos);
		int best = -1;
		float speed = client.player.getMainHandItem().getDestroySpeed(state);
		for (int slot = 0; slot < 9; slot++) {
			float other = client.player.getInventory().getItem(slot).getDestroySpeed(state);
			if (other > speed + 0.01F) {
				speed = other;
				best = slot;
			}
		}
		if (best >= 0) {
			Hotbar.select(client, best);
		}
		dig(client, pos);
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
