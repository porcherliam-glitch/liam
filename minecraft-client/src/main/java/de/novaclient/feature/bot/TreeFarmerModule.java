package de.novaclient.feature.bot;

import java.util.List;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Miner;
import de.novaclient.util.Walker;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.phys.Vec3;

/** Cuts down trees and plants new ones. */
public final class TreeFarmerModule extends Module {
	private final NumberSetting range = number("range", "Umkreis", 16, 4, 32, 2);
	private final BoolSetting replant = bool("replant", "Setzlinge pflanzen", true);
	private BlockPos log;
	private BlockPos stump;
	private int stuck;

	public TreeFarmerModule() {
		super("tree_farmer", "Tree Farmer", Category.BOTS, "Läuft zu Bäumen, fällt sie ganz und pflanzt neue Setzlinge.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		log = null;
		stump = null;
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null) {
			return;
		}
		if (stump != null && replant.on()) {
			int sapling = Hotbar.find(client, stack -> stack.is(ItemTags.SAPLINGS));
			BlockPos place = stump;
			stump = null;
			if (sapling >= 0 && client.level.isEmptyBlock(place) && Miner.inReach(client, place)) {
				Hotbar.useOn(client, place.below(), Direction.UP, sapling);
				return;
			}
		}
		if (log == null || !client.level.getBlockState(log).is(BlockTags.LOGS)) {
			if (log != null && client.level.getBlockState(log.below()).is(BlockTags.DIRT)) {
				stump = log;
			}
			log = nearest(client);
			stuck = 0;
			if (log == null) {
				return;
			}
		}
		if (Miner.inReach(client, log)) {
			Miner.digWithTool(client, log);
			return;
		}
		BlockPos way = blockingLeaf(client);
		if (way != null) {
			Miner.dig(client, way);
		} else if (Walker.towards(client, Vec3.atCenterOf(log), 1.2, false) || ++stuck > 200) {
			// Too high to reach from here: look for another one.
			log = null;
		}
	}

	private static BlockPos blockingLeaf(Minecraft client) {
		BlockPos ahead = client.player.blockPosition().relative(client.player.getDirection());
		for (BlockPos pos : List.of(ahead.above(), ahead)) {
			if (client.level.getBlockState(pos).is(BlockTags.LEAVES)) {
				return pos;
			}
		}
		return null;
	}

	private BlockPos nearest(Minecraft client) {
		BlockPos center = client.player.blockPosition();
		int radius = range.asInt();
		BlockPos best = null;
		double bestDistance = Double.MAX_VALUE;
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -4, -radius), center.offset(radius, 7, radius))) {
			// The lowest block of a tree first, so that nothing stays in the air
			double distance = pos.distSqr(center) + Math.max(0, pos.getY() - center.getY()) * 2;
			boolean reachable = pos.getY() - center.getY() < 6;
			if (distance < bestDistance && reachable && client.level.getBlockState(pos).is(BlockTags.LOGS)) {
				best = pos.immutable();
				bestDistance = distance;
			}
		}
		return best;
	}
}
