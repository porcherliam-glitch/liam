package de.novaclient.util;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Walks to a place and digs its way through everything in between, with stairs up and down. */
public final class Digger {
	public enum Result {
		MOVING, REACHED, BLOCKED
	}

	private Digger() {
	}

	/** @param close blocks between you and the target at which it counts as reached */
	public static Result step(Minecraft client, BlockPos target, double close) {
		LocalPlayer player = client.player;
		if (player.getEyePosition().distanceTo(Vec3.atCenterOf(target)) <= close) {
			return Result.REACHED;
		}
		BlockPos feet = BlockPos.containing(player.getX(), player.getY() + 0.2, player.getZ());
		int dx = target.getX() - feet.getX();
		int dz = target.getZ() - feet.getZ();
		int dy = target.getY() - feet.getY();
		Direction way = Math.abs(dx) >= Math.abs(dz) ? dx >= 0 ? Direction.EAST : Direction.WEST : dz >= 0 ? Direction.SOUTH : Direction.NORTH;
		// Stairs are as long as they are high, so climbing starts early enough.
		int climb = Math.abs(dy) > 1 && Math.abs(dy) >= Math.abs(dx) + Math.abs(dz) - 2 ? Integer.signum(dy) : 0;
		BlockPos next = feet.relative(way);
		List<BlockPos> cells = climb > 0 ? List.of(feet.above(2), next.above(2), next.above(1)) : climb < 0 ? List.of(next.above(1), next, next.below())
				: List.of(next.above(1), next);
		for (BlockPos cell : cells) {
			if (!Miner.isSolid(client, cell)) {
				continue;
			}
			BlockState state = client.level.getBlockState(cell);
			if (state.getDestroySpeed(client.level, cell) < 0 || Miner.nextToLava(client, cell)) {
				return Result.BLOCKED;
			}
			Miner.digWithTool(client, cell);
			return Result.MOVING;
		}
		BlockPos ground = climb > 0 ? next : climb < 0 ? next.below(2) : next.below();
		if (!Miner.isSolid(client, ground)) {
			if (client.level.getFluidState(ground).is(FluidTags.LAVA)) {
				return Result.BLOCKED;
			}
			// Missing ground is filled, except where a step down leads there anyway.
			boolean harmless = Miner.isSolid(client, ground.below()) || Miner.isSolid(client, ground.below(2));
			if (!harmless && !Hotbar.place(client, ground, Hotbar.blocks(client))) {
				return Result.BLOCKED;
			}
		}
		Walker.towards(client, Vec3.atBottomCenterOf(next), 0.15, false);
		return Result.MOVING;
	}
}
