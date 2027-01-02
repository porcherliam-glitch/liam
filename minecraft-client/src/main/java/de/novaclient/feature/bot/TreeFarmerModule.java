package de.novaclient.feature.bot;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.BlockScanner;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Cuts down whole trees, collects everything and plants new ones. */
public final class TreeFarmerModule extends BotModule {
	private static final TagKey<Block>[] KINDS = kinds();

	private NumberSetting radius;
	private ModeSetting kind;
	private BoolSetting replant;
	private BoolSetting pick;
	private NumberSetting amount;
	private BoolSetting meal;
	private BoolSetting effect;
	private final BlockScanner scanner = new BlockScanner(this::fits, 4000);
	private final Set<BlockPos> unreachable = new HashSet<>();
	private final Deque<BlockPos> tree = new ArrayDeque<>();
	private final List<BlockPos> stumps = new ArrayList<>();
	private int cut;
	private int patience;

	public TreeFarmerModule() {
		super("tree_farmer", "Tree Farmer", "Läuft zu Bäumen, fällt sie ganz, sammelt alles ein und pflanzt neue.");
	}

	@SuppressWarnings("unchecked")
	private static TagKey<Block>[] kinds() {
		return new TagKey[] {BlockTags.LOGS, BlockTags.OAK_LOGS, BlockTags.BIRCH_LOGS, BlockTags.SPRUCE_LOGS, BlockTags.JUNGLE_LOGS, BlockTags.ACACIA_LOGS, BlockTags.DARK_OAK_LOGS,
				BlockTags.CHERRY_LOGS, BlockTags.MANGROVE_LOGS};
	}

	@Override
	protected void describe() {
		radius = number("radius", "Suchen bis (Chunks)", 2, 1, 6, 1);
		kind = mode("kind", "Holz", "Alle", "Eiche", "Birke", "Fichte", "Tropenholz", "Akazie", "Schwarzeiche", "Kirsche", "Mangrove");
		replant = bool("replant", "Setzlinge pflanzen", true);
		pick = bool("pick", "Holz und Setzlinge aufsammeln", true);
		meal = bool("meal", "Knochenmehl auf Setzlinge streuen", false);
		effect = bool("effect", "Blätter fliegen beim Fällen", true);
		amount = number("amount", "Aufhören nach so viel Holz (0 = nie)", 0, 0, 2000, 16);
	}

	@Override
	protected void onEnable(Minecraft client) {
		super.onEnable(client);
		scanner.clear();
		unreachable.clear();
		tree.clear();
		stumps.clear();
		cut = 0;
	}

	@Override
	protected boolean mayReturn() {
		return true;
	}

	private boolean fits(BlockState state) {
		return state.is(KINDS[kind.index()]);
	}

	@Override
	protected void work(Minecraft client, LocalPlayer player) {
		scanner.tick(client, radius.asInt(), 60);
		if (amount.asInt() > 0 && cut >= amount.asInt()) {
			finish(cut + " Holz gefällt", true);
			return;
		}
		if (amount.get() > 0) {
			progress(cut / amount.get());
		}
		if (tree.isEmpty()) {
			if (replant.on() && plant(client) || pick.on() && collect(client, 9, stack -> stack.is(ItemTags.LOGS) || stack.is(ItemTags.SAPLINGS) || stack.is(Items.APPLE) || stack.is(Items.STICK))) {
				return;
			}
			if (meal.on() && fertilize(client)) {
				return;
			}
			choose(client);
			if (tree.isEmpty()) {
				status(scanner.isComplete() ? "Wartet, bis Bäume wachsen" : "Sucht Bäume");
				return;
			}
		}
		BlockPos log = tree.peek();
		if (!fits(client.level.getBlockState(log))) {
			cut++;
			if (effect.on()) {
				new Particles.Kind(Shape.LEAF).size(0.12F, 0.6F).life(34).gravity(0.005F).drag(0.92F).spin(0.1F).sway(0.014F).glow(0.25F).color(0xFF7FCB5A, 0xFFD9B25A)
						.burst(log.getX() + 0.5, log.getY() + 0.5, log.getZ() + 0.5, 6, 0.12);
			}
			tree.poll();
			patience = 0;
			return;
		}
		status("Fällt einen Baum, noch " + tree.size() + " Stämme (" + cut + " gefällt)");
		if (Miner.inReach(client, log)) {
			Vec3 point = Work.visiblePoint(client, log);
			BlockPos way = point == null ? leaf(client, log) : log;
			if (way != null && Work.mine(client, way, turnSpeed()) != Work.Result.IMPOSSIBLE) {
				navigator.stop();
				return;
			}
		}
		// Steps of dirt or cobblestone lead up to high trees.
		navigator.rules(PathFinder.Rules.WORK);
		Navigator.State state = navigator.go(client, Goal.reach(log));
		if (state == Navigator.State.UNREACHABLE || state == Navigator.State.ARRIVED && ++patience > 30) {
			unreachable.add(log);
			tree.poll();
			patience = 0;
			navigator.stop();
		}
	}

	/** Leaves that hide a log. */
	private static BlockPos leaf(Minecraft client, BlockPos log) {
		BlockHitResult hit = client.level.clip(new ClipContext(client.player.getEyePosition(), Vec3.atCenterOf(log), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, client.player));
		return hit.getType() == HitResult.Type.BLOCK && client.level.getBlockState(hit.getBlockPos()).is(BlockTags.LEAVES) ? hit.getBlockPos() : null;
	}

	/** All logs that belong together, from the bottom to the top. */
	private void choose(Minecraft client) {
		BlockPos first = scanner.nearest(client, unreachable);
		if (first == null) {
			return;
		}
		Set<BlockPos> seen = new HashSet<>();
		Deque<BlockPos> open = new ArrayDeque<>();
		open.add(first);
		seen.add(first);
		while (!open.isEmpty() && seen.size() < 200) {
			BlockPos pos = open.poll();
			for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
				if (!seen.contains(near) && !unreachable.contains(near) && fits(client.level.getBlockState(near))) {
					BlockPos copy = near.immutable();
					seen.add(copy);
					open.add(copy);
				}
			}
		}
		List<BlockPos> sorted = new ArrayList<>(seen);
		sorted.sort(Comparator.comparingInt(BlockPos::getY));
		tree.addAll(sorted);
		BlockPos lowest = sorted.getFirst();
		if (client.level.getBlockState(lowest.below()).is(BlockTags.DIRT)) {
			stumps.add(lowest);
		}
		navigator.stop();
	}

	/** Makes young trees near you grow at once. */
	private boolean fertilize(Minecraft client) {
		int slot = Hotbar.find(client, stack -> stack.is(Items.BONE_MEAL));
		if (slot < 0) {
			return false;
		}
		BlockPos feet = client.player.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-4, -2, -4), feet.offset(4, 2, 4))) {
			if (client.level.getBlockState(pos).is(BlockTags.SAPLINGS) && Miner.inReach(client, pos) && !client.player.getBoundingBox().inflate(0.6).intersects(new AABB(pos))) {
				status("Streut Knochenmehl");
				return Work.useOn(client, pos.immutable(), Direction.UP, slot, turnSpeed()) != Work.Result.IMPOSSIBLE;
			}
		}
		return false;
	}

	private boolean plant(Minecraft client) {
		int sapling = Hotbar.find(client, stack -> stack.is(ItemTags.SAPLINGS));
		if (sapling < 0) {
			int from = Hotbar.canSort(client) ? Hotbar.findAnywhere(client, stack -> stack.is(ItemTags.SAPLINGS)) : -1;
			if (from >= 0) {
				Hotbar.swap(client, from, 8);
			}
			return false;
		}
		stumps.removeIf(pos -> !client.level.isEmptyBlock(pos) || !client.level.getBlockState(pos.below()).is(BlockTags.DIRT));
		if (stumps.isEmpty()) {
			return false;
		}
		BlockPos place = stumps.getFirst();
		status("Pflanzt einen Setzling");
		boolean inside = client.player.getBoundingBox().intersects(new AABB(place));
		if (!inside && Miner.inReach(client, place.below())) {
			if (Work.useOn(client, place.below(), Direction.UP, sapling, turnSpeed()) != Work.Result.BUSY) {
				stumps.removeFirst();
			}
			return true;
		}
		navigator.rules(PathFinder.Rules.WALK);
		if (navigator.go(client, inside ? Goal.away(place, 2) : Goal.near(place, 2.5)) == Navigator.State.UNREACHABLE) {
			stumps.removeFirst();
		}
		return true;
	}

	@Override
	protected void mark(WorldCanvas canvas, Minecraft client, float partialTick) {
		canvas.throughWalls(true);
		BlockPos first = tree.peek();
		for (BlockPos pos : tree) {
			if (!pos.equals(first)) {
				canvas.box(new AABB(pos).inflate(0.01), argb(), 0.05F + 0.05F * Mth.sin(AnimationManager.time() * 3 + pos.getY()), 0.014F);
			}
		}
		for (BlockPos pos : stumps) {
			canvas.ground(Shape.RING, pos.getX() + 0.5, pos.getY() + 0.05, pos.getZ() + 0.5, 0.55F, 0, ThemeManager.SUCCESS, 1, 0.8F, 0.05F, 0);
		}
		canvas.throughWalls(false);
		if (first != null) {
			markWork(canvas, client, first, tree.size() + " Stämme");
		}
	}
}
