package de.novaclient.feature.bot;

import java.util.HashSet;
import java.util.Set;

import de.novaclient.feature.world.XRayModule;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.ModeSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Digger;
import de.novaclient.util.Miner;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Looks for ores and digs a tunnel to them. */
public final class OreMinerModule extends Module implements WorldEffect {
	private static final int RADIUS = 24;

	private final ModeSetting ore = mode("ore", "Erz", "Diamant", "Netherit", "Eisen", "Gold", "Redstone", "Lapis", "Smaragd", "Kohle", "Alle Erze");
	private final ThemedColor color = themedColor();
	private final Set<BlockPos> unreachable = new HashSet<>();
	private BlockPos target;
	private int search;

	public OreMinerModule() {
		super("ore_miner", "Auto Ore Miner", Category.BOTS, "Sucht Erze in der Nähe, gräbt sich hin und baut sie ab. Meidet Lava.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		target = null;
		search = 0;
		unreachable.clear();
	}

	private boolean fits(BlockState state) {
		return switch (ore.index()) {
			case 0 -> state.is(BlockTags.DIAMOND_ORES);
			case 1 -> state.is(Blocks.ANCIENT_DEBRIS);
			case 2 -> state.is(BlockTags.IRON_ORES);
			case 3 -> state.is(BlockTags.GOLD_ORES);
			case 4 -> state.is(BlockTags.REDSTONE_ORES);
			case 5 -> state.is(BlockTags.LAPIS_ORES);
			case 6 -> state.is(BlockTags.EMERALD_ORES);
			case 7 -> state.is(BlockTags.COAL_ORES);
			default -> XRayModule.isVisible(state);
		};
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null) {
			return;
		}
		if (target == null || !fits(client.level.getBlockState(target))) {
			target = null;
			if (--search > 0) {
				return;
			}
			target = nearest(client);
			if (target == null) {
				search = 40;
				Toasts.error(name(), "Kein Erz in der Nähe, lauf ein Stück weiter");
				return;
			}
		}
		if (Miner.inReach(client, target) && Digger.step(client, target, 3.2) == Digger.Result.REACHED) {
			if (Miner.nextToLava(client, target)) {
				unreachable.add(target);
				target = null;
				return;
			}
			Miner.digWithTool(client, target);
		} else if (Digger.step(client, target, 3.2) == Digger.Result.BLOCKED) {
			unreachable.add(target);
			target = null;
		}
	}

	private BlockPos nearest(Minecraft client) {
		BlockPos center = client.player.blockPosition();
		BlockPos best = null;
		double bestDistance = Double.MAX_VALUE;
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, -RADIUS, -RADIUS), center.offset(RADIUS, RADIUS, RADIUS))) {
			double distance = pos.distSqr(center);
			if (distance < bestDistance && fits(client.level.getBlockState(pos)) && !unreachable.contains(pos)) {
				best = pos.immutable();
				bestDistance = distance;
			}
		}
		return best;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (target != null) {
			canvas.throughWalls(true);
			canvas.box(new AABB(target).inflate(0.01), color.argb(), 0.2F, 0.02F);
			canvas.tracer(Vec3.atCenterOf(target), 1.2F, color.argb());
		}
	}
}
