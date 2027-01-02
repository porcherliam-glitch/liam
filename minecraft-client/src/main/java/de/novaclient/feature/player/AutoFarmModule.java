package de.novaclient.feature.player;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

import de.novaclient.feature.bot.BotModule;
import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.module.Category;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Aim;
import de.novaclient.util.BlockScanner;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Miner;
import de.novaclient.util.Tools;
import de.novaclient.util.path.Goal;
import de.novaclient.util.path.Navigator;
import de.novaclient.util.path.PathFinder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Harvests ripe fields, plants again and walks along the rows by itself. */
public final class AutoFarmModule extends BotModule {
	private BoolSetting walk;
	private NumberSetting radius;
	private BoolSetting replant;
	private BoolSetting tall;
	private BoolSetting melons;
	private BoolSetting wart;
	private BoolSetting pick;
	private BoolSetting meal;
	private NumberSetting perTick;
	private final BlockScanner scanner = new BlockScanner(this::isRipe, 4000);
	private final Set<BlockPos> unreachable = new HashSet<>();
	private BlockPos target;
	private int harvested;

	public AutoFarmModule() {
		super("auto_farm", "Auto Farm", Category.PLAYER, "Erntet reife Felder, pflanzt neu an und läuft selbst durch die Reihen.");
	}

	@Override
	protected void describe() {
		walk = bool("walk", "Selbst zu reifen Pflanzen laufen", true);
		radius = number("radius", "Suchen bis (Chunks)", 2, 1, 6, 1);
		radius.showIf(walk::on);
		replant = bool("replant", "Neu anpflanzen", true);
		tall = bool("tall", "Zuckerrohr, Bambus und Kakteen", true);
		melons = bool("melons", "Melonen und Kürbisse", true);
		wart = bool("wart", "Netherwarzen", true);
		pick = bool("pick", "Ernte aufsammeln", true);
		meal = bool("meal", "Knochenmehl auf unreife Pflanzen", false);
		perTick = number("per_tick", "Pflanzen pro Tick", 2, 1, 8, 1);
	}

	@Override
	protected void onEnable(Minecraft client) {
		super.onEnable(client);
		scanner.clear();
		unreachable.clear();
		target = null;
		harvested = 0;
	}

	@Override
	protected boolean mayReturn() {
		return true;
	}

	private boolean isRipe(BlockState state) {
		if (state.getBlock() instanceof CropBlock crop) {
			return crop.isMaxAge(state);
		}
		return wart.on() && state.is(Blocks.NETHER_WART) && state.getValue(NetherWartBlock.AGE) == 3 || melons.on() && (state.is(Blocks.MELON) || state.is(Blocks.PUMPKIN))
				|| tall.on() && (state.is(Blocks.SUGAR_CANE) || state.is(Blocks.CACTUS) || state.is(Blocks.BAMBOO));
	}

	/** Of tall plants the lowest block must stay. */
	private static boolean mayCut(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		boolean isTall = state.is(Blocks.SUGAR_CANE) || state.is(Blocks.CACTUS) || state.is(Blocks.BAMBOO);
		return !isTall || level.getBlockState(pos.below()).is(state.getBlock()) && !level.getBlockState(pos.below(2)).is(state.getBlock());
	}

	@Override
	protected void work(Minecraft client, LocalPlayer player) {
		int done = 0;
		BlockPos center = player.blockPosition();
		BlockPos looking = null;
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -2, -4), center.offset(4, 3, 4))) {
			if (done >= perTick.asInt()) {
				break;
			}
			if (!Miner.inReach(client, pos)) {
				continue;
			}
			BlockState state = client.level.getBlockState(pos);
			if (isRipe(state) && mayCut(client.level, pos)) {
				BlockPos plant = pos.immutable();
				Tools.take(client, state);
				if (state.getDestroyProgress(player, client.level, plant) >= 1) {
					client.gameMode.startDestroyBlock(plant, Direction.UP);
					player.swing(InteractionHand.MAIN_HAND);
					harvested++;
					new Particles.Kind(Shape.LEAF).size(0.11F, 0.5F).life(26).gravity(0.006F).drag(0.9F).spin(0.1F).sway(0.012F).glow(0.3F).color(0xFF8FE06A, 0xFFF0C04A)
							.burst(plant.getX() + 0.5, plant.getY() + 0.5, plant.getZ() + 0.5, 4, 0.10);
				} else {
					Miner.dig(client, plant);
				}
				looking = plant;
				done++;
			} else if (meal.on() && state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state) && Hotbar.find(client, stack -> stack.is(Items.BONE_MEAL)) >= 0) {
				Hotbar.useOn(client, pos.immutable(), Direction.UP, Hotbar.find(client, stack -> stack.is(Items.BONE_MEAL)));
				looking = pos.immutable();
				done++;
			} else if (replant.on() && client.level.isEmptyBlock(pos.above()) && (state.is(Blocks.FARMLAND) || state.is(Blocks.SOUL_SAND))) {
				int slot = seed(client, state.is(Blocks.SOUL_SAND));
				if (slot >= 0) {
					Hotbar.useOn(client, pos.immutable(), Direction.UP, slot);
					looking = pos.immutable();
					done++;
				}
			}
		}
		if (looking != null) {
			Aim.at(Aim.WORK, Vec3.atCenterOf(looking), turnSpeed() * 0.5F);
			status("Erntet (" + harvested + ")");
			return;
		}
		if (pick.on() && collect(client, 7, stack -> true)) {
			return;
		}
		if (!walk.on()) {
			status("Wartet, bis etwas reif ist (" + harvested + " geerntet)");
			return;
		}
		scanner.tick(client, radius.asInt(), 40);
		if (target == null || !isRipe(client.level.getBlockState(target)) || !mayCut(client.level, target)) {
			target = null;
			for (BlockPos pos : scanner.found()) {
				if (!unreachable.contains(pos) && isRipe(client.level.getBlockState(pos)) && mayCut(client.level, pos)
						&& (target == null || pos.distSqr(center) < target.distSqr(center))) {
					target = pos;
				}
			}
			navigator.stop();
		}
		if (target == null) {
			status("Wartet, bis etwas reif ist (" + harvested + " geerntet)");
			return;
		}
		status("Läuft zu reifen Pflanzen");
		navigator.rules(PathFinder.Rules.WALK);
		if (navigator.go(client, Goal.near(target, 2.5)) == Navigator.State.UNREACHABLE) {
			unreachable.add(target);
			target = null;
			navigator.stop();
		}
	}

	private static int seed(Minecraft client, boolean nether) {
		Predicate<ItemStack> wanted = stack -> nether ? stack.is(Items.NETHER_WART) : stack.getItem() instanceof BlockItem item && item.getBlock() instanceof CropBlock;
		int slot = Hotbar.find(client, wanted);
		if (slot < 0 && Hotbar.canSort(client)) {
			int from = Hotbar.findAnywhere(client, wanted);
			if (from >= 0) {
				Hotbar.swap(client, from, 8);
			}
		}
		return slot;
	}
}
