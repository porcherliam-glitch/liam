package de.novaclient.util.path;

import net.minecraft.core.BlockPos;

/** Where a way should end. */
public interface Goal {
	boolean isReached(BlockPos feet);

	/** At least this much is still missing, in blocks. */
	double estimate(BlockPos feet);

	/** Not further away than this from a place. */
	static Goal near(BlockPos place, double distance) {
		return new Goal() {
			@Override
			public boolean isReached(BlockPos feet) {
				return Math.sqrt(feet.distSqr(place)) <= distance;
			}

			@Override
			public double estimate(BlockPos feet) {
				return Math.max(0, flight(feet, place) - distance);
			}
		};
	}

	/** Close enough to dig or use a block. */
	static Goal reach(BlockPos block) {
		return new Goal() {
			@Override
			public boolean isReached(BlockPos feet) {
				double dx = feet.getX() - block.getX();
				double dy = feet.getY() + 1.12 - block.getY();
				double dz = feet.getZ() - block.getZ();
				return dx * dx + dy * dy + dz * dz <= 3.7 * 3.7 && !(dx == 0 && dz == 0 && block.getY() == feet.getY() - 1);
			}

			@Override
			public double estimate(BlockPos feet) {
				return Math.max(0, flight(feet, block) - 3.5);
			}
		};
	}

	/** Close enough to place a block, without standing where it will be. */
	static Goal build(BlockPos block) {
		Goal reach = reach(block);
		return new Goal() {
			@Override
			public boolean isReached(BlockPos feet) {
				boolean inside = feet.getX() == block.getX() && feet.getZ() == block.getZ() && block.getY() >= feet.getY() - 1 && block.getY() <= feet.getY() + 1;
				return !inside && reach.isReached(feet);
			}

			@Override
			public double estimate(BlockPos feet) {
				return reach.estimate(feet);
			}
		};
	}

	/** Any height at this column. */
	static Goal column(int x, int z, double distance) {
		return new Goal() {
			@Override
			public boolean isReached(BlockPos feet) {
				return Math.hypot(feet.getX() - x, feet.getZ() - z) <= distance;
			}

			@Override
			public double estimate(BlockPos feet) {
				return Math.max(0, Math.hypot(feet.getX() - x, feet.getZ() - z) - distance);
			}
		};
	}

	/** As far away from a place as wanted. */
	static Goal away(BlockPos place, double distance) {
		return new Goal() {
			@Override
			public boolean isReached(BlockPos feet) {
				return Math.sqrt(feet.distSqr(place)) >= distance;
			}

			@Override
			public double estimate(BlockPos feet) {
				return Math.max(0, distance - Math.sqrt(feet.distSqr(place)));
			}
		};
	}

	private static double flight(BlockPos from, BlockPos to) {
		return Math.sqrt(from.distSqr(to));
	}
}
