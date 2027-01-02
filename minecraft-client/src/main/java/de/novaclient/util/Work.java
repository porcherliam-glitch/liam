package de.novaclient.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CartographyTableBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.LoomBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.StonecutterBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Digs, places and uses things the way a careful player does: first look at it, then do it. */
public final class Work {
	public enum Result {
		/** Still turning, digging or waiting. */
		BUSY,
		DONE,
		/** Cannot be seen or reached from here. */
		IMPOSSIBLE
	}

	private static BlockPos current;
	private static int waited;
	private static BlockPos failed;
	private static BlockPos failedFrom;

	private Work() {
	}

	/** Digs a block. Call it every tick until it says done. */
	public static Result mine(Minecraft client, BlockPos pos, float turnSpeed) {
		BlockState state = client.level.getBlockState(pos);
		if (state.isAir() || state.getDestroySpeed(client.level, pos) < 0) {
			return state.isAir() ? Result.DONE : Result.IMPOSSIBLE;
		}
		if (pos.equals(failed) && client.player.blockPosition().equals(failedFrom)) {
			return Result.IMPOSSIBLE;
		}
		Vec3 point = visiblePoint(client, pos);
		if (point == null) {
			return Result.IMPOSSIBLE;
		}
		wait(pos);
		Aim.at(Aim.WORK, point, turnSpeed);
		Tools.take(client, state);
		if (client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos)) {
			Miner.dig(client, pos, hit.getDirection());
			waited = 0;
		} else if (waited > 25) {
			// Not from this place; somewhere else it may work.
			waited = 0;
			failed = pos.immutable();
			failedFrom = client.player.blockPosition();
			return Result.IMPOSSIBLE;
		}
		return Result.BUSY;
	}

	/** Like {@link #mine}, but first digs away what hides the block. */
	public static Result mineThrough(Minecraft client, BlockPos pos, float turnSpeed) {
		Result result = mine(client, pos, turnSpeed);
		if (result != Result.IMPOSSIBLE) {
			return result;
		}
		BlockHitResult hit = client.level.clip(new ClipContext(client.player.getEyePosition(), Vec3.atCenterOf(pos), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, client.player));
		BlockPos before = hit.getBlockPos();
		if (hit.getType() != HitResult.Type.BLOCK || before.equals(pos) || client.level.getBlockState(before).hasBlockEntity() || Miner.nextToLava(client, before)) {
			return Result.IMPOSSIBLE;
		}
		return mine(client, before, turnSpeed) == Result.IMPOSSIBLE ? Result.IMPOSSIBLE : Result.BUSY;
	}

	private static void wait(BlockPos pos) {
		if (pos.equals(current)) {
			waited++;
		} else {
			current = pos.immutable();
			waited = 0;
		}
	}

	/** Places the block of a hotbar slot at a free place. */
	public static Result place(Minecraft client, BlockPos pos, int slot, float turnSpeed) {
		if (!client.level.getBlockState(pos).canBeReplaced()) {
			return Result.DONE;
		}
		if (slot < 0) {
			return Result.IMPOSSIBLE;
		}
		BlockHitResult hit = support(client, pos);
		if (hit == null) {
			return Result.IMPOSSIBLE;
		}
		wait(pos);
		Aim.at(Aim.WORK, hit.getLocation(), turnSpeed);
		if (Aim.angleTo(client.player, hit.getLocation()) > (turnSpeed >= 100 ? 180 : 9)) {
			return waited > 30 ? Result.IMPOSSIBLE : Result.BUSY;
		}
		if (waited > 45) {
			waited = 0;
			return Result.IMPOSSIBLE;
		}
		if (client.player.getInventory().getSelectedSlot() != slot) {
			Hotbar.select(client, slot);
		}
		client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit);
		client.player.swing(InteractionHand.MAIN_HAND);
		return client.level.getBlockState(pos).canBeReplaced() ? Result.BUSY : Result.DONE;
	}

	/** Uses the item of a slot on a side of a block. */
	public static Result useOn(Minecraft client, BlockPos pos, Direction side, int slot, float turnSpeed) {
		Vec3 point = Vec3.atCenterOf(pos).relative(side, 0.5);
		wait(pos);
		Aim.at(Aim.WORK, point, turnSpeed);
		if (client.player.getEyePosition().distanceTo(point) > client.player.blockInteractionRange()) {
			return Result.IMPOSSIBLE;
		}
		if (Aim.angleTo(client.player, point) > (turnSpeed >= 100 ? 180 : 9)) {
			return waited > 30 ? Result.IMPOSSIBLE : Result.BUSY;
		}
		if (slot >= 0) {
			Hotbar.select(client, slot);
		}
		client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, new BlockHitResult(point, side, pos, false));
		client.player.swing(InteractionHand.MAIN_HAND);
		return Result.DONE;
	}

	/** A place on the block that the eye can see and the hand can reach, or null. */
	public static Vec3 visiblePoint(Minecraft client, BlockPos pos) {
		Vec3 eyes = client.player.getEyePosition();
		VoxelShape shape = client.level.getBlockState(pos).getShape(client.level, pos);
		if (shape.isEmpty()) {
			return null;
		}
		AABB box = shape.bounds().move(pos);
		double range = client.player.blockInteractionRange();
		Vec3 middle = box.getCenter();
		if (sees(client, eyes, middle, pos, range)) {
			return middle;
		}
		// Otherwise the middle of the largest visible part, so that a small movement does not hide it
		Vec3 best = null;
		int most = 0;
		for (Direction side : Direction.values()) {
			Vec3 face = new Vec3(Mth.lerp(0.5 + side.getStepX() * 0.49, box.minX, box.maxX), Mth.lerp(0.5 + side.getStepY() * 0.49, box.minY, box.maxY),
					Mth.lerp(0.5 + side.getStepZ() * 0.49, box.minZ, box.maxZ));
			// Sides that look away cannot be seen.
			if (face.subtract(eyes).dot(Vec3.atLowerCornerOf(side.getUnitVec3i())) >= 0) {
				continue;
			}
			List<Vec3> seen = new ArrayList<>();
			Vec3 sum = Vec3.ZERO;
			for (int a = -2; a <= 2; a++) {
				for (int b = -2; b <= 2; b++) {
					double x = side.getAxis() == Direction.Axis.X ? 0 : a * 0.21 * (box.maxX - box.minX);
					double y = side.getAxis() == Direction.Axis.Y ? 0 : (side.getAxis() == Direction.Axis.X ? a : b) * 0.21 * (box.maxY - box.minY);
					double z = side.getAxis() == Direction.Axis.Z ? 0 : b * 0.21 * (box.maxZ - box.minZ);
					Vec3 point = face.add(x, y, z);
					if (sees(client, eyes, point, pos, range)) {
						seen.add(point);
						sum = sum.add(point);
					}
				}
			}
			if (seen.size() > most) {
				most = seen.size();
				Vec3 center = sum.scale(1.0 / most);
				best = seen.stream().min(Comparator.comparingDouble(point -> point.distanceToSqr(center))).orElse(null);
			}
		}
		return best;
	}

	private static boolean sees(Minecraft client, Vec3 eyes, Vec3 point, BlockPos pos, double range) {
		Vec3 way = point.subtract(eyes);
		if (way.length() > range + 0.4) {
			return false;
		}
		Vec3 end = eyes.add(way.normalize().scale(range));
		BlockHitResult hit = client.level.clip(new ClipContext(eyes, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, client.player));
		return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos);
	}

	/** Blocks that open or switch when clicked: nothing can be put against them. */
	public static boolean reacts(BlockState state) {
		Block block = state.getBlock();
		return state.hasBlockEntity() || block instanceof DoorBlock || block instanceof TrapDoorBlock || block instanceof FenceGateBlock || block instanceof ButtonBlock || block instanceof LeverBlock
				|| block instanceof CraftingTableBlock || block instanceof AnvilBlock || block instanceof BedBlock || block instanceof CakeBlock || block instanceof NoteBlock || block instanceof DiodeBlock
				|| block instanceof GrindstoneBlock || block instanceof CartographyTableBlock || block instanceof LoomBlock || block instanceof StonecutterBlock || block instanceof FlowerPotBlock
				|| block instanceof RespawnAnchorBlock;
	}

	/** The side of a neighbor to click on so that a block appears at this place, or null. Visible sides come first. */
	public static BlockHitResult support(Minecraft client, BlockPos pos) {
		Vec3 eyes = client.player.getEyePosition();
		BlockHitResult hidden = null;
		for (Direction direction : Direction.values()) {
			BlockPos neighbour = pos.relative(direction);
			BlockState state = client.level.getBlockState(neighbour);
			if (state.canBeReplaced() || state.getShape(client.level, neighbour).isEmpty() || reacts(state)) {
				continue;
			}
			Direction side = direction.getOpposite();
			Vec3 point = Vec3.atCenterOf(neighbour).relative(side, 0.5);
			if (eyes.distanceTo(point) > client.player.blockInteractionRange()) {
				continue;
			}
			BlockHitResult hit = new BlockHitResult(point, side, neighbour, false);
			BlockHitResult seen = client.level.clip(new ClipContext(eyes, point.add(Vec3.atLowerCornerOf(side.getUnitVec3i()).scale(-0.02)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE,
					client.player));
			if (seen.getType() == HitResult.Type.BLOCK && seen.getBlockPos().equals(neighbour) && seen.getDirection() == side) {
				return hit;
			}
			if (hidden == null) {
				hidden = hit;
			}
		}
		return hidden;
	}
}
