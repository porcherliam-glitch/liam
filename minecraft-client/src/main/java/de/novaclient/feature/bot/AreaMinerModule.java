package de.novaclient.feature.bot;

import java.util.HashSet;
import java.util.Set;

import de.novaclient.fx.Marks;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Aim;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Miner;
import de.novaclient.util.Work;
import de.novaclient.util.path.Goal;
import de.novaclient.util.path.Navigator;
import de.novaclient.util.path.PathFinder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Empties a whole box in front of you, layer by layer. */
public final class AreaMinerModule extends BotModule {
	private NumberSetting width;
	private NumberSetting length;
	private NumberSetting depth;
	private NumberSetting height;
	private ModeSetting start;
	private BoolSetting liquids;
	private BoolSetting full;
	private final Set<BlockPos> skipped = new HashSet<>();
	private BlockPos low;
	private BlockPos high;
	private BlockPos current;
	private int layer;
	private int total;
	private int left;
	private int lost;
	private int first;
	private long began;

	public AreaMinerModule() {
		super("area_miner", "Auto Area Miner", "Gräbt einen Bereich komplett leer, läuft selbst und stopft Wasser und Lava.");
	}

	@Override
	protected void describe() {
		width = number("width", "Breite", 7, 1, 64, 1);
		length = number("length", "Länge", 7, 1, 64, 1);
		depth = number("depth", "Tiefe nach unten", 3, 0, 120, 1);
		height = number("height", "Höhe nach oben", 2, 1, 20, 1);
		start = mode("start", "Bereich liegt", "Vor dir", "Um dich herum");
		liquids = bool("liquids", "Wasser und Lava mit Blöcken stopfen", true);
		full = bool("full", "Stoppen, wenn das Inventar voll ist", true);
	}

	@Override
	protected void onEnable(Minecraft client) {
		super.onEnable(client);
		low = null;
		current = null;
		skipped.clear();
		lost = 0;
		began = 0;
	}

	@Override
	protected boolean mayReturn() {
		return true;
	}

	/** Blocks that are left, for the test. */
	public int left() {
		return left;
	}

	private void plan(LocalPlayer player) {
		BlockPos feet = player.blockPosition();
		Direction ahead = player.getDirection();
		Direction side = ahead.getClockWise();
		int first = start.index() == 0 ? 1 : -(length.asInt() / 2);
		BlockPos a = feet.relative(ahead, first).relative(side, -(width.asInt() / 2)).below(depth.asInt());
		BlockPos b = feet.relative(ahead, first + length.asInt() - 1).relative(side, width.asInt() - 1 - width.asInt() / 2).above(height.asInt() - 1);
		low = new BlockPos(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()));
		high = new BlockPos(Math.max(a.getX(), b.getX()), b.getY(), Math.max(a.getZ(), b.getZ()));
		layer = high.getY();
		total = 0;
		for (BlockPos pos : BlockPos.betweenClosed(low, high)) {
			total += isWork(player.level(), pos) ? 1 : 0;
		}
		left = total;
	}

	private boolean isWork(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (skipped.contains(pos) || state.isAir()) {
			return false;
		}
		if (!state.getFluidState().isEmpty() && state.canBeReplaced()) {
			return liquids.on() && state.getFluidState().isSource();
		}
		return state.getDestroySpeed(level, pos) >= 0;
	}

	@Override
	protected void work(Minecraft client, LocalPlayer player) {
		if (low == null) {
			plan(player);
		}
		if (full.on() && player.getInventory().getFreeSlot() < 0) {
			finish("Das Inventar ist voll", false);
			return;
		}
		if (current == null || !isWork(client.level, current)) {
			current = next(client, player);
		}
		if (current == null) {
			finish(lost == 0 ? "Der Bereich ist leer" : "Fertig, " + lost + " Blöcke waren nicht erreichbar", lost == 0);
			return;
		}
		if (began == 0) {
			began = System.currentTimeMillis();
			first = left;
		}
		progress(total == 0 ? 0 : 1 - left / (double) total);
		status("Noch " + left + " von " + total + " Blöcken" + rest());
		BlockState state = client.level.getBlockState(current);
		boolean liquid = !state.getFluidState().isEmpty() && state.canBeReplaced();
		Work.Result result = liquid ? Work.place(client, current, Hotbar.blocks(client), turnSpeed()) : Miner.inReach(client, current) ? Work.mine(client, current, turnSpeed())
				: Work.Result.IMPOSSIBLE;
		if (result == Work.Result.DONE) {
			current = null;
			return;
		}
		if (result == Work.Result.BUSY) {
			navigator.stop();
			return;
		}
		navigator.rules(PathFinder.Rules.WORK);
		Navigator.State state2 = navigator.go(client, liquid ? Goal.near(current, 3) : Goal.reach(current));
		if (state2 == Navigator.State.UNREACHABLE || state2 == Navigator.State.ARRIVED) {
			BlockPos other = state2 == Navigator.State.ARRIVED ? visibleNeighbour(client) : null;
			if (other != null) {
				current = other;
			} else {
				skipped.add(current);
				lost++;
				current = null;
			}
			navigator.stop();
		}
	}

	/** How long it will still take, as soon as that can be said. */
	private String rest() {
		int done = first - left;
		if (done < 12) {
			return "";
		}
		long seconds = (System.currentTimeMillis() - began) / 1000 * left / done;
		return seconds < 90 ? ", noch etwa " + Math.max(5, seconds / 5 * 5) + " Sek." : ", noch etwa " + (seconds + 30) / 60 + " Min.";
	}

	/** Any block of this layer that can be seen from here. */
	private BlockPos visibleNeighbour(Minecraft client) {
		BlockPos eyes = BlockPos.containing(client.player.getEyePosition());
		for (BlockPos pos : BlockPos.betweenClosed(eyes.offset(-4, -4, -4), eyes.offset(4, 4, 4))) {
			if (isInside(pos) && isWork(client.level, pos) && Work.visiblePoint(client, pos) != null) {
				return pos.immutable();
			}
		}
		return null;
	}

	private boolean isInside(BlockPos pos) {
		return pos.getX() >= low.getX() && pos.getX() <= high.getX() && pos.getY() >= low.getY() && pos.getY() <= high.getY() && pos.getZ() >= low.getZ() && pos.getZ() <= high.getZ();
	}

	/** The highest layer first. In it the block that is near and close to where the camera already looks. */
	private BlockPos next(Minecraft client, LocalPlayer player) {
		Vec3 eyes = player.getEyePosition();
		for (; layer >= low.getY(); layer--) {
			BlockPos best = null;
			double bestValue = Double.MAX_VALUE;
			int here = 0;
			for (int x = low.getX(); x <= high.getX(); x++) {
				for (int z = low.getZ(); z <= high.getZ(); z++) {
					BlockPos pos = new BlockPos(x, layer, z);
					if (!isWork(client.level, pos)) {
						continue;
					}
					here++;
					Vec3 middle = Vec3.atCenterOf(pos);
					double distance = eyes.distanceTo(middle);
					double value = distance + (distance < 5 ? Aim.angleTo(player, middle) / 40 : 10);
					// The block under your own feet last
					if (pos.equals(player.blockPosition().below())) {
						value += 50;
					}
					if (value < bestValue) {
						bestValue = value;
						best = pos;
					}
				}
			}
			if (best != null) {
				left = here + (layer - low.getY()) * (high.getX() - low.getX() + 1) * (high.getZ() - low.getZ() + 1);
				return best;
			}
		}
		left = 0;
		return null;
	}

	@Override
	protected void mark(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (low == null) {
			return;
		}
		AABB whole = AABB.encapsulatingFullBlocks(low, high).inflate(0.02);
		Marks.corners(canvas, whole, argb(), 0.2F);
		// What is still there fills the box from below; a bright line runs at the layer of the moment
		AABB rest = new AABB(whole.minX, whole.minY, whole.minZ, whole.maxX, Math.min(whole.maxY, layer + 1.02), whole.maxZ);
		canvas.box(rest, argb(), 0.05F, 0.02F);
		canvas.throughWalls(true);
		Vec3 top = new Vec3((whole.minX + whole.maxX) / 2, whole.maxY + 0.6, (whole.minZ + whole.maxZ) / 2);
		canvas.label(top, Math.round(Math.max(0, progress()) * 100) + " %", left + " Blöcke übrig", argb());
		canvas.throughWalls(false);
		if (current != null) {
			markWork(canvas, client, current, null);
		}
	}
}
