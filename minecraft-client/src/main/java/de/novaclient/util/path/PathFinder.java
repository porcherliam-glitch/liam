package de.novaclient.util.path;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import de.novaclient.NovaClient;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

/**
 * Finds a way through the world: walks, jumps, falls, swims, climbs, and if allowed digs and builds. Searches on a
 * thread of its own, so that it never stops the game.
 */
public final class PathFinder {
	/** What the way may use. */
	public record Rules(boolean dig, boolean build, boolean leaves, int fall) {
		public static final Rules WALK = new Rules(false, false, true, 3);
		public static final Rules WORK = new Rules(true, true, true, 3);

		public Rules falling(int deeper) {
			return new Rules(dig, build, leaves, Math.max(fall, deeper));
		}

		public boolean mayDig(BlockState state) {
			return dig || leaves && state.is(BlockTags.LEAVES);
		}
	}

	private static final class Node {
		private final BlockPos pos;
		private Node from;
		private double cost = Double.MAX_VALUE;
		private double total;
		private boolean closed;

		private Node(BlockPos pos) {
			this.pos = pos;
		}
	}

	private record Entry(Node node, double total) {
	}

	private static final int LIMIT = 150_000;
	private static final long TIME = 1_500_000_000L;
	private static final ExecutorService THREAD = Executors.newSingleThreadExecutor(task -> {
		Thread thread = new Thread(task, "NOVA paths");
		thread.setDaemon(true);
		thread.setPriority(Thread.MIN_PRIORITY);
		return thread;
	});

	private final Level level;
	private final Goal goal;
	private final Rules rules;
	private final Set<BlockPos> avoid;
	private final Long2ObjectOpenHashMap<Node> nodes = new Long2ObjectOpenHashMap<>();
	private final PriorityQueue<Entry> open = new PriorityQueue<>(Comparator.comparingDouble(Entry::total));
	private Node best;
	private double bestEstimate = Double.MAX_VALUE;
	private Node finish;
	private volatile boolean done;
	private volatile boolean cancelled;
	private int visited;
	private final Long2FloatOpenHashMap floors = new Long2FloatOpenHashMap();
	private final Long2ByteOpenHashMap frees = new Long2ByteOpenHashMap();

	public PathFinder(Level level, BlockPos start, Goal goal, Rules rules, Set<BlockPos> avoid) {
		this.level = level;
		this.goal = goal;
		this.rules = rules;
		this.avoid = Set.copyOf(avoid);
		Node first = node(start);
		first.cost = 0;
		first.total = goal.estimate(start);
		best = first;
		bestEstimate = first.total;
		open.add(new Entry(first, first.total));
	}

	/** Starts the search in the background. */
	public PathFinder start() {
		THREAD.execute(() -> {
			try {
				search();
			} catch (RuntimeException exception) {
				// The world changed in the middle of the search; what was found so far is still good.
				NovaClient.LOGGER.debug("Way not found", exception);
			} finally {
				done = true;
			}
		});
		return this;
	}

	public boolean isDone() {
		return done;
	}

	/** What the search did, for the test. */
	public String report() {
		return visited + " places, " + (finish != null ? "way found" : open.isEmpty() ? "everything searched" : "given up") + ", " + Math.round(missing()) + " missing at "
				+ (finish != null ? finish : best).pos.toShortString();
	}

	public void cancel() {
		cancelled = true;
	}

	private void search() {
		long end = System.nanoTime() + TIME;
		while (!cancelled) {
			Entry entry = open.poll();
			if (entry == null || visited > LIMIT || (visited & 63) == 0 && System.nanoTime() > end) {
				return;
			}
			Node node = entry.node;
			if (node.closed) {
				continue;
			}
			node.closed = true;
			visited++;
			if (goal.isReached(node.pos)) {
				finish = node;
				return;
			}
			double estimate = goal.estimate(node.pos);
			if (estimate < bestEstimate - 0.01) {
				bestEstimate = estimate;
				best = node;
			}
			expand(node);
		}
	}

	/** True if the way really leads to the goal and not only closer to it. */
	public boolean isComplete() {
		return finish != null;
	}

	/** How much is missing at the end of the way. */
	public double missing() {
		return finish != null ? 0 : bestEstimate;
	}

	public List<BlockPos> path() {
		List<BlockPos> path = new ArrayList<>();
		for (Node node = finish != null ? finish : best; node != null; node = node.from) {
			path.add(node.pos);
		}
		Collections.reverse(path);
		return path;
	}

	private Node node(BlockPos pos) {
		return nodes.computeIfAbsent(pos.asLong(), key -> new Node(pos.immutable()));
	}

	private void reach(Node from, BlockPos to, double cost) {
		if (avoid.contains(to)) {
			cost += 40;
		}
		Node node = node(to);
		double total = from.cost + cost;
		if (node.closed || total >= node.cost) {
			return;
		}
		node.from = from;
		node.cost = total;
		// A little greedy, which searches much less and hardly makes the way longer
		node.total = total + goal.estimate(to) * 1.3;
		open.add(new Entry(node, node.total));
	}

	// ------------------------------------------------------------------ the world

	/** Height of the floor inside this block space, from 0 to 0.6, or NaN if one cannot stand there. */
	public static double floor(Level level, BlockPos pos) {
		BlockState here = level.getBlockState(pos);
		VoxelShape shape = here.getCollisionShape(level, pos);
		if (!shape.isEmpty()) {
			double top = shape.max(Direction.Axis.Y);
			return top <= 0.6 && !isHarmful(here) ? top : Double.NaN;
		}
		BlockPos below = pos.below();
		BlockState ground = level.getBlockState(below);
		VoxelShape groundShape = ground.getCollisionShape(level, below);
		if (groundShape.isEmpty() || isHarmful(ground)) {
			return Double.NaN;
		}
		double top = groundShape.max(Direction.Axis.Y);
		return top > 0.8 && top <= 1.0 ? top - 1 : Double.NaN;
	}

	/** Hurts or holds whoever touches it. */
	public static boolean isHarmful(BlockState state) {
		return state.is(Blocks.LAVA) || state.is(BlockTags.FIRE) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS) || state.is(Blocks.SWEET_BERRY_BUSH)
				|| state.is(Blocks.COBWEB) || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.WITHER_ROSE) || state.is(BlockTags.CAMPFIRES) || state.getFluidState().is(FluidTags.LAVA)
				|| state.is(Blocks.POINTED_DRIPSTONE);
	}

	/** Nothing in the way of a body. */
	public static boolean isFree(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (isHarmful(state)) {
			return false;
		}
		return state.getCollisionShape(level, pos).isEmpty();
	}

	// The same places are asked for many times during one search.

	private double floor(BlockPos pos) {
		long key = pos.asLong();
		float known = floors.getOrDefault(key, -9);
		if (known == -9) {
			known = (float) floor(level, pos);
			floors.put(key, known);
		}
		return known;
	}

	private boolean isFree(BlockPos pos) {
		long key = pos.asLong();
		byte known = frees.getOrDefault(key, (byte) -1);
		if (known < 0) {
			known = (byte) (isFree(level, pos) ? 1 : 0);
			frees.put(key, known);
		}
		return known == 1;
	}

	private boolean isLow(BlockPos pos) {
		return isFree(pos) || level.getBlockState(pos).getCollisionShape(level, pos).max(Direction.Axis.Y) <= 0.6 && !isHarmful(level.getBlockState(pos));
	}

	private boolean isWater(BlockPos pos) {
		return level.getFluidState(pos).is(FluidTags.WATER);
	}

	private boolean isLadder(BlockPos pos) {
		return level.getBlockState(pos).is(BlockTags.CLIMBABLE);
	}

	/** Cost to dig a block away, or a negative number if it must stay. */
	private double digCost(BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.getCollisionShape(level, pos).isEmpty() && !isHarmful(state)) {
			return 0;
		}
		float hardness = state.getDestroySpeed(level, pos);
		if (!rules.mayDig(state) || hardness < 0 || hardness > 25 || state.hasBlockEntity() || isHarmful(state)) {
			return -1;
		}
		for (Direction direction : Direction.values()) {
			if (direction != Direction.DOWN && !level.getFluidState(pos.relative(direction)).isEmpty()) {
				return -1;
			}
		}
		return 1.6 + hardness * 1.2;
	}

	// ------------------------------------------------------------------ steps

	private void expand(Node node) {
		BlockPos at = node.pos;
		double here = floor(at);
		boolean swimming = isWater(at);
		boolean climbing = isLadder(at);
		double base = Double.isNaN(here) ? 0 : here;
		// Head out of the water: from here only a place right beside can be reached, nobody jumps off water.
		boolean hovering = Double.isNaN(here) && !swimming && !climbing && isWater(at.below()) && isFree(at);
		for (Direction direction : Direction.Plane.HORIZONTAL) {
			BlockPos side = at.relative(direction);
			if (!level.isLoaded(side)) {
				continue;
			}
			sideways(node, side, base, swimming || climbing, hovering);
		}
		if (hovering) {
			return;
		}
		if (!swimming) {
			diagonal(node, 1, 1, base);
			diagonal(node, 1, -1, base);
			diagonal(node, -1, 1, base);
			diagonal(node, -1, -1, base);
		}
		if (swimming || climbing) {
			if (isFree(at.above(2)) && isFree(at.above())) {
				reach(node, at.above(), 1.6);
			}
			if (isFree(at.below()) && (climbing || goal.estimate(at.below()) < goal.estimate(at))) {
				reach(node, at.below(), 1.3);
			}
		}
		if ((rules.dig || rules.leaves) && !swimming) {
			BlockPos below = at.below();
			double cost = digCost(below);
			// Only if there is solid ground one further down
			if (cost > 0 && !Double.isNaN(floorAfterDigging(below))) {
				reach(node, below, cost + 1);
			}
		}
		if (rules.build && !Double.isNaN(here) && isFree(at.above(2)) && isFree(at.above()) && !swimming) {
			reach(node, at.above(), 5);
		}
	}

	/** Is there ground under a block that is dug away? */
	private double floorAfterDigging(BlockPos pos) {
		BlockPos below = pos.below();
		BlockState ground = level.getBlockState(below);
		VoxelShape shape = ground.getCollisionShape(level, below);
		return shape.isEmpty() || isHarmful(ground) || shape.max(Direction.Axis.Y) > 1.0 ? Double.NaN : 0;
	}

	private void sideways(Node node, BlockPos side, double base, boolean floating, boolean hovering) {
		BlockPos at = node.pos;
		// Straight on, also over half blocks
		double ground = floor(side);
		if (!Double.isNaN(ground) && isLow(side) && isFree(side.above()) && ground - base <= 0.62) {
			reach(node, side, 1);
			return;
		}
		if (isWater(side) && isFree(side) && isFree(side.above())) {
			reach(node, side, isWater(side.above()) ? 4 : 1.8);
			return;
		}
		// One up
		BlockPos up = side.above();
		double upper = floor(up);
		if (!hovering && !Double.isNaN(upper) && 1 + upper - base <= 1.25 && isLow(up) && isFree(up.above()) && isFree(at.above(2))) {
			reach(node, up, 1.7);
			return;
		}
		// Down
		if (isFree(side) && isFree(side.above())) {
			for (int down = 1; down <= 12; down++) {
				BlockPos lower = side.below(down);
				if (isWater(lower)) {
					reach(node, lower, 1.2 + down * 0.3);
					return;
				}
				if (!Double.isNaN(floor(lower)) && isLow(lower)) {
					if (down <= rules.fall) {
						// Falls that hurt are the last choice.
						reach(node, lower, 1.2 + down * 0.35 + Math.max(0, down - 3) * 9);
					}
					break;
				}
				if (!isFree(lower)) {
					break;
				}
			}
			if (rules.build && !floating && !hovering && level.getBlockState(side.below()).canBeReplaced()) {
				reach(node, side, 4.5);
			}
			return;
		}
		if (!rules.dig && !rules.leaves || floating) {
			return;
		}
		// Through the wall, or up a step cut into it
		double lower = digCost(side);
		double head = digCost(side.above());
		if (lower >= 0 && head >= 0 && !Double.isNaN(floorAfterDigging(side))) {
			// Without ground under the feet digging takes five times as long.
			reach(node, side, 1 + (lower + head) * (hovering ? 4 : 1));
		}
		if (hovering) {
			return;
		}
		double roof = digCost(at.above(2));
		double top = digCost(side.above(2));
		if (head >= 0 && roof >= 0 && top >= 0 && !Double.isNaN(floorAfterDigging(side.above()))) {
			reach(node, side.above(), 2 + head + roof + top);
		}
	}

	private void diagonal(Node node, int dx, int dz, double base) {
		BlockPos at = node.pos;
		BlockPos to = at.offset(dx, 0, dz);
		if (!level.isLoaded(to)) {
			return;
		}
		double ground = floor(to);
		if (Double.isNaN(ground) || Math.abs(ground - base) > 0.1 || !isFree(to.above()) || !isLow(to)) {
			return;
		}
		// The body must not touch the corners.
		for (BlockPos corner : List.of(at.offset(dx, 0, 0), at.offset(0, 0, dz))) {
			if (!isLow(corner) || !isFree(corner.above())) {
				return;
			}
		}
		reach(node, to, 1.42);
	}
}
