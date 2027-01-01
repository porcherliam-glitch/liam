package de.novaclient.feature.player;

import de.novaclient.feature.world.XRayModule;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Miner;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Mines everything around you. */
public final class NukerModule extends Module implements WorldEffect {
	private final boolean beds;
	private final ModeSetting filter;
	private final NumberSetting range = number("range", "Umkreis", 4, 1, 5, 0.5);
	private final BoolSetting keepFloor = bool("keep_floor", "Boden unter dir stehen lassen", true);
	private final ThemedColor color = themedColor();
	private Block wanted;
	private BlockPos current;

	/** @param beds only beds, for Bedwars */
	public NukerModule(boolean beds) {
		super(beds ? "bed_breaker" : "nuker", beds ? "Bedwars Breaker" : "Nuker", Category.PLAYER,
				beds ? "Baut Betten in deiner Nähe durch Blöcke hindurch ab." : "Baut alle Blöcke um dich herum ab.");
		this.beds = beds;
		filter = beds ? null : mode("filter", "Was", "Nur die Sorte vor dir", "Alles", "Nur Erze");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		wanted = null;
		current = null;
	}

	private boolean fits(Minecraft client, BlockPos pos) {
		BlockState state = client.level.getBlockState(pos);
		if (beds) {
			return state.getBlock() instanceof BedBlock;
		}
		if (state.isAir() || state.getDestroySpeed(client.level, pos) < 0 || !state.getFluidState().isEmpty() && state.canBeReplaced()
				|| keepFloor.on() && pos.getY() < client.player.getBlockY()) {
			return false;
		}
		return switch (filter.index()) {
			case 0 -> state.is(wanted);
			case 1 -> true;
			default -> XRayModule.isVisible(state);
		};
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null) {
			return;
		}
		if (!beds && filter.index() == 0) {
			if (client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK && client.options.keyAttack.isDown()) {
				wanted = client.level.getBlockState(hit.getBlockPos()).getBlock();
			}
			if (wanted == null) {
				return;
			}
		}
		if (current == null || !fits(client, current) || client.player.getEyePosition().distanceTo(Vec3.atCenterOf(current)) > range.get() + 0.5) {
			current = nearest(client);
		}
		if (current != null) {
			Miner.dig(client, current);
		}
	}

	private BlockPos nearest(Minecraft client) {
		Vec3 eyes = client.player.getEyePosition();
		BlockPos center = BlockPos.containing(eyes);
		int radius = (int) Math.ceil(range.get());
		BlockPos best = null;
		double bestDistance = range.get();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
			double distance = eyes.distanceTo(Vec3.atCenterOf(pos));
			if (distance <= bestDistance && fits(client, pos)) {
				best = pos.immutable();
				bestDistance = distance;
			}
		}
		return best;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (current != null) {
			canvas.box(new AABB(current).inflate(0.01), color.argb(), 0.18F, 0.022F);
		}
	}
}
