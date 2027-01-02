package de.novaclient.feature.bot;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import de.novaclient.feature.render.BlockEspModule;
import de.novaclient.fx.Marks;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.BlockScanner;
import de.novaclient.util.Miner;
import de.novaclient.util.Work;
import de.novaclient.util.path.Goal;
import de.novaclient.util.path.Navigator;
import de.novaclient.util.path.PathFinder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Looks for ores, digs its way to them and takes the whole vein. */
public final class OreMinerModule extends BotModule {
	private BoolSetting diamond;
	private BoolSetting netherite;
	private BoolSetting emerald;
	private BoolSetting gold;
	private BoolSetting iron;
	private BoolSetting redstone;
	private BoolSetting lapis;
	private BoolSetting coal;
	private BoolSetting copper;
	private NumberSetting radius;
	private BoolSetting strip;
	private NumberSetting stripHeight;
	private BoolSetting full;
	private BoolSetting pick;
	private ModeSetting order;
	private NumberSetting most;
	private BoolSetting show;
	private final Map<String, Integer> found = new LinkedHashMap<>();
	private String name = "";
	private final BlockScanner scanner = new BlockScanner(this::fits, 3000);
	private final Set<BlockPos> unreachable = new HashSet<>();
	private BlockPos target;
	private BlockPos tunnel;
	private Direction way = Direction.NORTH;
	private int mined;
	private int patience;

	public OreMinerModule() {
		super("ore_miner", "Auto Ore Miner", "Sucht Erze, gräbt sich hin und baut die ganze Ader ab. Meidet Lava und Wasser.");
	}

	@Override
	protected void describe() {
		heading("Erze");
		diamond = bool("diamond", "Diamant", true);
		netherite = bool("netherite", "Netherit", true);
		emerald = bool("emerald", "Smaragd", false);
		gold = bool("gold", "Gold", false);
		iron = bool("iron", "Eisen", false);
		redstone = bool("redstone", "Redstone", false);
		lapis = bool("lapis", "Lapis", false);
		coal = bool("coal", "Kohle", false);
		copper = bool("copper", "Kupfer", false);
		heading("Verhalten");
		radius = number("radius", "Suchen bis (Chunks)", 3, 1, 8, 1);
		strip = bool("strip", "Sonst Tunnel graben", true);
		stripHeight = number("strip_height", "Höhe der Tunnel (Y)", -54, -60, 100, 1);
		stripHeight.showIf(strip::on);
		pick = bool("pick", "Erze aufsammeln", true);
		order = mode("order", "Reihenfolge", "Nächstes zuerst", "Wertvollstes zuerst");
		most = number("most", "Aufhören nach (Erze, 0 = nie)", 0, 0, 500, 5);
		show = bool("show", "Alle gefundenen Erze zeigen", true);
		full = bool("full", "Stoppen, wenn das Inventar voll ist", true);
	}

	@Override
	protected void onEnable(Minecraft client) {
		super.onEnable(client);
		target = null;
		tunnel = null;
		mined = 0;
		found.clear();
		unreachable.clear();
		scanner.clear();
		if (client.player != null) {
			way = client.player.getDirection();
		}
	}

	@Override
	protected boolean mayReturn() {
		return true;
	}

	/** "12 Diamanterz, 3 Antiker Schrott" */
	private String summary() {
		return found.isEmpty() ? "nichts gefunden" : found.entrySet().stream().map(entry -> entry.getValue() + "x " + entry.getKey()).collect(Collectors.joining(", "));
	}

	private static int worth(BlockState state) {
		return state.is(Blocks.ANCIENT_DEBRIS) ? 9 : state.is(BlockTags.DIAMOND_ORES) ? 8 : state.is(BlockTags.EMERALD_ORES) ? 7 : state.is(BlockTags.GOLD_ORES) ? 5 : state.is(BlockTags.LAPIS_ORES) ? 4
				: state.is(BlockTags.REDSTONE_ORES) ? 3 : state.is(BlockTags.IRON_ORES) ? 3 : 1;
	}

	private BlockPos choose(Minecraft client) {
		if (order.index() == 0) {
			return scanner.nearest(client, unreachable);
		}
		BlockPos best = null;
		double bestValue = Double.MAX_VALUE;
		for (BlockPos pos : scanner.found()) {
			BlockState state = client.level.getBlockState(pos);
			double value = Math.sqrt(pos.distSqr(client.player.blockPosition())) - worth(state) * 100;
			if (!unreachable.contains(pos) && fits(state) && value < bestValue) {
				best = pos;
				bestValue = value;
			}
		}
		return best;
	}

	private boolean fits(BlockState state) {
		return diamond.on() && state.is(BlockTags.DIAMOND_ORES) || netherite.on() && state.is(Blocks.ANCIENT_DEBRIS) || emerald.on() && state.is(BlockTags.EMERALD_ORES)
				|| gold.on() && (state.is(BlockTags.GOLD_ORES)) || iron.on() && state.is(BlockTags.IRON_ORES) || redstone.on() && state.is(BlockTags.REDSTONE_ORES)
				|| lapis.on() && state.is(BlockTags.LAPIS_ORES) || coal.on() && state.is(BlockTags.COAL_ORES) || copper.on() && state.is(BlockTags.COPPER_ORES);
	}

	@Override
	protected void work(Minecraft client, LocalPlayer player) {
		if (full.on() && player.getInventory().getFreeSlot() < 0) {
			finish("Das Inventar ist voll: " + summary(), true);
			return;
		}
		scanner.tick(client, radius.asInt(), 60);
		if (target != null && !fits(client.level.getBlockState(target))) {
			mined++;
			found.merge(name, 1, Integer::sum);
			// The rest of the vein first
			target = neighbour(client, target);
			navigator.stop();
		}
		if (most.get() > 0) {
			progress(mined / most.get());
			if (mined >= most.asInt() && !(pick.on() && collect(client, 5, stack -> true))) {
				finish(summary(), true);
				return;
			}
		}
		if (target == null && pick.on() && collect(client, 5, stack -> true)) {
			return;
		}
		if (target == null) {
			target = choose(client);
		}
		if (target == null) {
			if (!scanner.isComplete()) {
				status("Sucht Erze");
			} else if (strip.on()) {
				tunnel(client, player);
			} else {
				finish("Kein Erz mehr in der Nähe: " + summary(), mined > 0);
			}
			return;
		}
		tunnel = null;
		name = client.level.getBlockState(target).getBlock().getName().getString();
		status("Gräbt zu " + name + " (" + Math.round(Math.sqrt(target.distSqr(player.blockPosition()))) + " m), " + mined
				+ " abgebaut");
		if (Miner.inReach(client, target)) {
			if (Miner.nextToLava(client, target)) {
				giveUp();
				return;
			}
			Work.Result result = Work.mineThrough(client, target, turnSpeed());
			if (result != Work.Result.IMPOSSIBLE) {
				patience = 0;
				navigator.stop();
				return;
			}
		}
		navigator.rules(PathFinder.Rules.WORK);
		Navigator.State state = navigator.go(client, Goal.near(target, 1.5));
		if (state == Navigator.State.UNREACHABLE || state == Navigator.State.ARRIVED && ++patience > 12) {
			giveUp();
		}
	}

	private void giveUp() {
		unreachable.add(target);
		target = null;
		patience = 0;
		navigator.stop();
	}

	private BlockPos neighbour(Minecraft client, BlockPos from) {
		for (BlockPos pos : BlockPos.betweenClosed(from.offset(-1, -1, -1), from.offset(1, 1, 1))) {
			if (!unreachable.contains(pos) && fits(client.level.getBlockState(pos))) {
				return pos.immutable();
			}
		}
		return null;
	}

	/** Goes down to the wanted height and then straight on, until the search finds something. */
	private void tunnel(Minecraft client, LocalPlayer player) {
		BlockPos feet = player.blockPosition();
		int height = Mth.clamp(stripHeight.asInt(), client.level.getMinY() + 6, client.level.getMaxY() - 4);
		if (tunnel == null || feet.distSqr(tunnel) < 6) {
			int down = height - feet.getY();
			int step = Math.max(8, Math.min(24, Math.abs(down)));
			tunnel = new BlockPos(feet.getX() + way.getStepX() * step, feet.getY() + Mth.clamp(down, -step, step), feet.getZ() + way.getStepZ() * step);
			navigator.stop();
		}
		status("Kein Erz in der Nähe, gräbt einen Tunnel auf Höhe " + height);
		navigator.rules(PathFinder.Rules.WORK);
		if (navigator.go(client, Goal.near(tunnel, 2)) == Navigator.State.UNREACHABLE) {
			way = way.getClockWise();
			tunnel = null;
			navigator.stop();
		}
	}

	@Override
	protected void mark(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (show.on()) {
			canvas.throughWalls(true);
			int shown = 0;
			for (BlockPos pos : scanner.found()) {
				if (!pos.equals(target) && shown < 80 && canvas.distance(pos.getX(), pos.getY(), pos.getZ()) < 48 && fits(client.level.getBlockState(pos))) {
					Marks.corners(canvas, new AABB(pos), Colors.fade(BlockEspModule.paint(client.level.getBlockState(pos)), 0.55F), 0.22F);
					shown++;
				}
			}
			canvas.throughWalls(false);
		}
		if (target != null) {
			markWork(canvas, client, target, name);
			canvas.throughWalls(true);
			canvas.tracer(Vec3.atCenterOf(target), 1.2F, argb());
			canvas.throughWalls(false);
		}
	}
}
