package de.novaclient.fx;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

/** Prepares groups of blocks for drawing: touching blocks melt into one shape with a single outline. */
public final class Cells {
	/**
	 * @param sides bits of the visible sides in the order north, south, down, up, west, east
	 * @param edges bits of the visible edges: number of the corner times three plus the axis
	 */
	public record Cell(int x, int y, int z, int sides, int edges) {
		public Vec3 center() {
			return new Vec3(x + 0.5, y + 0.5, z + 0.5);
		}
	}

	private static final Direction[] SIDES = {Direction.NORTH, Direction.SOUTH, Direction.DOWN, Direction.UP, Direction.WEST, Direction.EAST};

	private Cells() {
	}

	/** @param merge false draws every block alone */
	public static List<Cell> of(Collection<BlockPos> blocks, boolean merge) {
		LongOpenHashSet all = new LongOpenHashSet(blocks.size());
		if (merge) {
			for (BlockPos pos : blocks) {
				all.add(pos.asLong());
			}
		}
		List<Cell> cells = new ArrayList<>(blocks.size());
		for (BlockPos pos : blocks) {
			int sides = 0;
			for (int i = 0; i < 6; i++) {
				if (!all.contains(pos.relative(SIDES[i]).asLong())) {
					sides |= 1 << i;
				}
			}
			int edges = 0;
			for (int corner = 0; corner < 8; corner++) {
				for (int axis = 0; axis < 3; axis++) {
					if ((corner >> axis & 1) != 0) {
						continue;
					}
					int[] a = new int[3];
					int[] b = new int[3];
					int first = (axis + 1) % 3;
					int second = (axis + 2) % 3;
					a[first] = (corner >> first & 1) == 0 ? -1 : 1;
					b[second] = (corner >> second & 1) == 0 ? -1 : 1;
					boolean one = all.contains(BlockPos.asLong(pos.getX() + a[0], pos.getY() + a[1], pos.getZ() + a[2]));
					boolean two = all.contains(BlockPos.asLong(pos.getX() + b[0], pos.getY() + b[1], pos.getZ() + b[2]));
					boolean both = all.contains(BlockPos.asLong(pos.getX() + a[0] + b[0], pos.getY() + a[1] + b[1], pos.getZ() + a[2] + b[2]));
					// Outer edges, and inner ones where the group has a corner
					if (!one && !two || one && two && !both) {
						edges |= 1 << corner * 3 + axis;
					}
				}
			}
			if (sides != 0) {
				cells.add(new Cell(pos.getX(), pos.getY(), pos.getZ(), sides, edges));
			}
		}
		return cells;
	}
}
