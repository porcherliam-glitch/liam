package de.novaclient.util.path;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Aim;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Walker;
import de.novaclient.util.Work;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Walks along a way: looks for it, follows it, removes what is in the way and looks for a new one if it gets stuck. */
public final class Navigator {
	public enum State {
		IDLE, SEARCHING, WALKING, ARRIVED, UNREACHABLE
	}

	private final Set<BlockPos> avoid = new HashSet<>();
	private PathFinder finder;
	private Goal goal;
	private PathFinder.Rules rules = PathFinder.Rules.WALK;
	private List<BlockPos> path = List.of();
	private boolean complete;
	private int index;
	private State state = State.IDLE;
	private Vec3 last = Vec3.ZERO;
	private int still;
	private BlockPos step = BlockPos.ZERO;
	private int tries;
	private int age;
	private int failures;
	private String report = "";
	private int pause;
	private int deep;
	private double closest = Double.MAX_VALUE;
	private boolean look = true;
	private boolean sprint = true;
	private float lookSpeed = 18;

	public void rules(PathFinder.Rules newRules) {
		rules = newRules;
	}

	/** @param follow turns the camera in the direction of the way */
	public void view(boolean follow, float speed) {
		look = follow;
		lookSpeed = speed;
	}

	public void sprint(boolean value) {
		sprint = value;
	}

	public State state() {
		return state;
	}

	/** How the last search went, for the test. */
	public String report() {
		return state + " " + remaining() + ", " + report + (deep > 3 ? ", falls " + deep : "") + (avoid.isEmpty() ? "" : ", avoids " + avoid.size());
	}

	public int remaining() {
		return Math.max(0, path.size() - index);
	}

	public void stop() {
		if (finder != null) {
			finder.cancel();
		}
		goal = null;
		finder = null;
		path = List.of();
		index = 0;
		state = State.IDLE;
		avoid.clear();
		failures = 0;
		still = 0;
		pause = 0;
		deep = 0;
		closest = Double.MAX_VALUE;
	}

	/** Goes on towards a goal; call it every tick. The goal may move a little each time. */
	public State go(Minecraft client, Goal newGoal) {
		LocalPlayer player = client.player;
		BlockPos feet = feet(client);
		if (newGoal.isReached(feet) && (player.onGround() || player.isInWater() || player.onClimbable())) {
			state = State.ARRIVED;
			path = List.of();
			finder = null;
			goal = newGoal;
			failures = 0;
			deep = 0;
			closest = Double.MAX_VALUE;
			return state;
		}
		goal = newGoal;
		age++;
		pause--;
		boolean stands = player.onGround() || player.isInWater() || player.onClimbable();
		boolean wrongEnd = !path.isEmpty() && complete && !goal.isReached(path.getLast());
		boolean nearEnd = !complete && remaining() < 5;
		if (finder == null && stands && pause <= 0 && (path.isEmpty() || index >= path.size() || age > 8 && (wrongEnd || nearEnd) || age > 120)) {
			start(client, feet);
		}
		if (finder != null && finder.isDone()) {
			List<BlockPos> found = finder.path();
			double missing = finder.missing();
			complete = finder.isComplete();
			report = finder.report();
			finder = null;
			boolean better = complete || missing < closest - 1;
			closest = Math.min(closest, missing);
			if (better) {
				failures = 0;
			} else {
				failures++;
				// New chunks may arrive in a moment, and sometimes only a deeper fall helps.
				pause = 15;
				deep = Math.min(3 + failures * 2, 3 + (int) Math.max(0, (player.getHealth() - 8) * 0.8));
			}
			if (found.size() > 1) {
				path = found;
				index = nearest(feet);
			}
			if (failures > 5) {
				state = State.UNREACHABLE;
				path = List.of();
				return state;
			}
		}
		if (path.isEmpty() || index >= path.size()) {
			state = State.SEARCHING;
			return state;
		}
		state = State.WALKING;
		follow(client, feet);
		return state;
	}

	private void start(Minecraft client, BlockPos feet) {
		finder = new PathFinder(client.level, feet, goal, deep > 3 ? rules.falling(deep) : rules, avoid).start();
		age = 0;
	}

	/** The block space in which the player stands, also on half blocks and while jumping. */
	public static BlockPos feet(Minecraft client) {
		LocalPlayer player = client.player;
		BlockPos feet = BlockPos.containing(player.getX(), player.getY() + 0.1, player.getZ());
		if (player.onGround() && Double.isNaN(PathFinder.floor(client.level, feet))) {
			// On the edge of a block: the one that carries counts.
			double x = player.getX() - feet.getX() - 0.5;
			double z = player.getZ() - feet.getZ() - 0.5;
			BlockPos sideX = feet.offset(x > 0 ? 1 : -1, 0, 0);
			BlockPos sideZ = feet.offset(0, 0, z > 0 ? 1 : -1);
			BlockPos first = Math.abs(x) > Math.abs(z) ? sideX : sideZ;
			BlockPos second = first == sideX ? sideZ : sideX;
			for (BlockPos other : List.of(first, second, feet.offset(x > 0 ? 1 : -1, 0, z > 0 ? 1 : -1))) {
				if (!Double.isNaN(PathFinder.floor(client.level, other)) && PathFinder.isFree(client.level, other.above())) {
					return other;
				}
			}
		}
		return feet;
	}

	private int nearest(BlockPos feet) {
		int best = 0;
		double distance = Double.MAX_VALUE;
		for (int i = 0; i < Math.min(path.size(), 12); i++) {
			double here = path.get(i).distSqr(feet);
			if (here <= distance) {
				distance = here;
				best = i;
			}
		}
		return Math.min(best + 1, path.size() - 1);
	}

	private void follow(Minecraft client, BlockPos feet) {
		LocalPlayer player = client.player;
		while (index < path.size() && isPassed(player, index)) {
			index++;
		}
		if (index >= path.size()) {
			// The end of a part of the way: look for the rest.
			return;
		}
		BlockPos next = path.get(index);
		if (player.position().distanceToSqr(Vec3.atBottomCenterOf(next)) > 30) {
			path = List.of();
			return;
		}
		if (!next.equals(step)) {
			step = next;
			tries = 0;
		}
		if (clear(client, feet, next)) {
			still = 0;
			if (player.isInWater()) {
				// Stay at the surface, or the block gets out of reach again and again.
				Walker.move(Vec3.ZERO, true, false, false);
			}
			return;
		}
		if (++tries > 160) {
			// Moving, but not getting anywhere
			tries = 0;
			block(next);
			return;
		}
		watch(client, next);
		if (path.isEmpty()) {
			return;
		}

		int ahead = index;
		while (ahead + 1 < path.size() && ahead < index + 7 && isStraight(client, player.position(), path.get(ahead + 1))) {
			ahead++;
		}
		Vec3 target = Vec3.atBottomCenterOf(path.get(ahead));
		Vec3 way = new Vec3(target.x - player.getX(), 0, target.z - player.getZ());
		double distance = way.length();
		boolean up = next.getY() > player.getY() + 0.62;
		boolean water = player.isInWater();
		double stepDistance = Math.hypot(next.getX() + 0.5 - player.getX(), next.getZ() + 0.5 - player.getZ());
		boolean jump = water && (next.getY() >= feet.getY() || player.isUnderWater()) || player.onClimbable() && next.getY() > feet.getY()
				|| up && player.onGround() && stepDistance < 1.45 && (stepDistance > 0.25 || next.getX() == feet.getX()) || still > 12 && player.onGround();
		boolean sneak = water && next.getY() < feet.getY() - 1;
		// Before edges a little slower, to land on the right block
		boolean drop = next.getY() < player.getY() - 1.5;
		double speed = Math.min(1, distance < 0.25 ? distance * 4 : 1) * (drop && stepDistance < 1.2 ? 0.75 : 1);
		boolean run = sprint && !drop && !up && (ahead > index && distance > 2.2 || water);
		Walker.move(distance < 0.02 ? Vec3.ZERO : way.scale(speed / distance), jump, sneak, run);
		if (look) {
			int far = Math.min(path.size() - 1, Math.max(ahead, index + 3));
			Vec3 point = Vec3.atBottomCenterOf(path.get(far)).add(0, 1.45, 0);
			if (point.subtract(player.getEyePosition()).horizontalDistance() > 1.2) {
				Aim.at(Aim.WALK, point, lookSpeed);
			}
		}
	}

	private boolean isPassed(LocalPlayer player, int at) {
		BlockPos node = path.get(at);
		double dx = node.getX() + 0.5 - player.getX();
		double dz = node.getZ() + 0.5 - player.getZ();
		double away = Math.sqrt(dx * dx + dz * dz);
		double dy = player.getY() - node.getY();
		if (at > 0 && node.getY() > path.get(at - 1).getY() && !player.isInWater() && !player.onClimbable() && !(player.onGround() && dy > -0.1)) {
			// Up a step counts when you stand on it.
			return false;
		}
		// Standing on the block above it does not count: that one still has to be dug away.
		if (dy < -0.3 || dy > (player.onGround() ? 0.65 : 1.1)) {
			return false;
		}
		if (away < 0.32) {
			return true;
		}
		if (at + 1 < path.size() && away < 1.1) {
			// Already past it, on the way to the following one
			BlockPos after = path.get(at + 1);
			double nx = after.getX() + 0.5 - player.getX();
			double nz = after.getZ() + 0.5 - player.getZ();
			return after.getY() == node.getY() && Math.sqrt(nx * nx + nz * nz) < 1.0;
		}
		return false;
	}

	/** Can one simply walk there in a straight line, without steps and holes? */
	private boolean isStraight(Minecraft client, Vec3 from, BlockPos to) {
		if (client.player.isInWater() || Math.abs(to.getY() - from.y) > 0.3) {
			return false;
		}
		Vec3 way = new Vec3(to.getX() + 0.5 - from.x, 0, to.getZ() + 0.5 - from.z);
		double length = way.length();
		if (length < 0.1) {
			return true;
		}
		Vec3 side = new Vec3(-way.z / length * 0.32, 0, way.x / length * 0.32);
		for (double done = 0.3; done < length; done += 0.35) {
			for (int edge = -1; edge <= 1; edge += 2) {
				Vec3 spot = from.add(way.scale(done / length)).add(side.scale(edge));
				BlockPos cell = BlockPos.containing(spot.x, to.getY() + 0.01, spot.z);
				double floor = PathFinder.floor(client.level, cell);
				if (Double.isNaN(floor) || Math.abs(floor) > 0.1 || !PathFinder.isFree(client.level, cell.above())) {
					return false;
				}
			}
		}
		return true;
	}

	/** Digs or builds what the next step needs. Returns true while busy. */
	private boolean clear(Minecraft client, BlockPos feet, BlockPos next) {
		if (rules.dig() || rules.leaves()) {
			List<BlockPos> cells = new ArrayList<>();
			if (next.getY() > feet.getY()) {
				cells.add(feet.above(2));
			}
			cells.add(next.above());
			cells.add(next);
			if (next.getY() < feet.getY() && (next.getX() != feet.getX() || next.getZ() != feet.getZ())) {
				for (int y = next.getY() + 2; y <= feet.getY() + 1; y++) {
					cells.add(new BlockPos(next.getX(), y, next.getZ()));
				}
			}
			for (BlockPos cell : cells) {
				if (rules.mayDig(client.level.getBlockState(cell)) && !PathFinder.isFree(client.level, cell) && !(cell.equals(next) && !Double.isNaN(PathFinder.floor(client.level, next)))) {
					Work.Result result = Work.mine(client, cell, 40);
					if (result == Work.Result.IMPOSSIBLE) {
						block(next);
					}
					return true;
				}
			}
		}
		if (rules.build()) {
			BlockPos ground = next.below();
			boolean sameColumn = next.getX() == feet.getX() && next.getZ() == feet.getZ();
			boolean tower = sameColumn && index > 0 && path.get(index - 1).getY() < next.getY() && client.level.getBlockState(ground).canBeReplaced();
			if (tower && !client.player.isInWater() && !client.player.onClimbable()) {
				// A tower under your own feet: to the middle, jump, and put the block below
				Vec3 middle = Vec3.atBottomCenterOf(next).subtract(client.player.position()).multiply(1, 0, 1);
				Walker.move(middle.length() < 0.08 ? Vec3.ZERO : middle.normalize().scale(Math.min(1, middle.length() * 3)), client.player.onGround() && middle.length() < 0.35, false, false);
				Vec3 floor = Vec3.atBottomCenterOf(ground);
				Aim.at(Aim.WORK, floor, 90);
				if (client.player.getY() > next.getY() - 0.02) {
					int slot = Hotbar.blocks(client);
					if (slot < 0) {
						block(next);
					} else {
						Hotbar.place(client, ground, slot);
					}
				}
				return true;
			}
			if (!sameColumn && next.getY() == feet.getY() && Double.isNaN(PathFinder.floor(client.level, next)) && !client.level.getFluidState(next).is(FluidTags.WATER)
					&& client.level.getBlockState(ground).canBeReplaced()) {
				Work.Result result = Work.place(client, ground, Hotbar.blocks(client), 60);
				if (result == Work.Result.IMPOSSIBLE) {
					block(next);
				}
				// To the edge without falling down
				Vec3 way = Vec3.atBottomCenterOf(next).subtract(client.player.position()).multiply(1, 0, 1);
				Walker.move(way.length() < 0.1 ? Vec3.ZERO : way.normalize().scale(0.6), false, true, false);
				return true;
			}
		}
		return false;
	}

	/** Notices standing still. */
	private void watch(Minecraft client, BlockPos next) {
		Vec3 now = client.player.position();
		if (now.distanceToSqr(last) > 0.0016) {
			still = Math.max(0, still - 2);
		} else {
			still++;
		}
		last = now;
		if (still > 32) {
			block(next);
		}
	}

	private void block(BlockPos place) {
		avoid.add(place.immutable());
		path = List.of();
		still = 0;
		failures++;
	}

	/** A line of light along the way. */
	public void render(WorldCanvas canvas, int color) {
		float time = AnimationManager.time();
		for (int i = Math.max(1, index); i < path.size() && i < index + 90; i++) {
			Vec3 from = Vec3.atBottomCenterOf(path.get(i - 1)).add(0, 0.12, 0);
			Vec3 to = Vec3.atBottomCenterOf(path.get(i)).add(0, 0.12, 0);
			float run = 0.45F + 0.55F * Mth.square(Mth.sin(i * 0.35F - time * 4));
			canvas.ribbon(from, to, 0.05F, 0.05F, Colors.fade(color, run), Colors.fade(color, run), 0.8F);
		}
		if (!path.isEmpty() && complete) {
			BlockPos end = path.getLast();
			canvas.ground(Shape.RUNE, end.getX() + 0.5, end.getY() + 0.05, end.getZ() + 0.5, 0.8F, 0, color, 1, 0, 0, time);
		}
	}
}
