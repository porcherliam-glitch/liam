package de.novaclient.feature.movement;

import de.novaclient.util.path.PathFinder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The direction to walk in to stay on a circle. */
public final class Circling {
	private Circling() {
	}

	/** @param side 1 or -1 */
	public static Vec3 way(Vec3 from, Vec3 middle, double radius, int side) {
		double dx = from.x - middle.x;
		double dz = from.z - middle.z;
		double away = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
		// Further out straight to the circle, on the circle along it
		double inwards = Mth.clamp((away - radius) * 0.9, -1, 1);
		double along = Math.sqrt(Math.max(0, 1 - inwards * inwards));
		return new Vec3(-dz / away * side * along - dx / away * inwards, 0, dx / away * side * along - dz / away * inwards).normalize();
	}

	/** Is there ground within three blocks below the next steps, and nothing that hurts? */
	public static boolean isSafe(Level level, Vec3 from, Vec3 way) {
		for (double ahead = 0.6; ahead <= 1.4; ahead += 0.4) {
			BlockPos pos = BlockPos.containing(from.add(way.scale(ahead)).add(0, 0.2, 0));
			boolean ground = false;
			for (int down = 0; down <= 3 && !ground; down++) {
				BlockState state = level.getBlockState(pos.below(down));
				if (PathFinder.isHarmful(state)) {
					return false;
				}
				ground = !state.getCollisionShape(level, pos.below(down)).isEmpty() || !state.getFluidState().isEmpty();
			}
			if (!ground) {
				return false;
			}
		}
		return true;
	}
}
