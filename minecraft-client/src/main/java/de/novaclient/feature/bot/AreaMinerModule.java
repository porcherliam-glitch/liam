package de.novaclient.feature.bot;

import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Miner;
import de.novaclient.util.Walker;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Empties a whole box in front of you, layer by layer. */
public final class AreaMinerModule extends Module implements WorldEffect {
	private final NumberSetting width = number("width", "Breite", 7, 1, 32, 1);
	private final NumberSetting length = number("length", "Länge", 7, 1, 32, 1);
	private final NumberSetting depth = number("depth", "Tiefe nach unten", 3, 0, 60, 1);
	private final NumberSetting height = number("height", "Höhe nach oben", 2, 1, 10, 1);
	private final ThemedColor color = themedColor();
	private BlockPos low;
	private BlockPos high;
	private BlockPos current;
	private int left;

	public AreaMinerModule() {
		super("area_miner", "Auto Area Miner", Category.BOTS, "Gräbt einen Bereich vor dir komplett leer und läuft selbst hin.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		low = null;
		current = null;
	}

	/** Blocks that are left, for the test. */
	public int left() {
		return left;
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null) {
			return;
		}
		if (low == null) {
			BlockPos feet = client.player.blockPosition();
			Direction ahead = client.player.getDirection();
			Direction side = ahead.getClockWise();
			BlockPos a = feet.relative(ahead).relative(side, -(width.asInt() / 2)).below(depth.asInt());
			BlockPos b = feet.relative(ahead, length.asInt()).relative(side, width.asInt() - 1 - width.asInt() / 2).above(height.asInt() - 1);
			low = new BlockPos(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()));
			high = new BlockPos(Math.max(a.getX(), b.getX()), b.getY(), Math.max(a.getZ(), b.getZ()));
		}
		if (current == null || !isWork(client, current) || !Miner.inReach(client, current)) {
			current = next(client);
		}
		if (current == null) {
			Toasts.success(name(), "Der Bereich ist leer");
			setEnabled(false);
			return;
		}
		if (Miner.inReach(client, current)) {
			Miner.digWithTool(client, current);
		} else {
			Walker.towards(client, Vec3.atCenterOf(current), 1, false);
		}
	}

	private static boolean isWork(Minecraft client, BlockPos pos) {
		BlockState state = client.level.getBlockState(pos);
		return !state.isAir() && state.getFluidState().isEmpty() && state.getDestroySpeed(client.level, pos) >= 0 && !Miner.nextToLava(client, pos);
	}

	/** The highest layer first, and there the nearest block. */
	private BlockPos next(Minecraft client) {
		Vec3 eyes = client.player.getEyePosition();
		BlockPos best = null;
		double bestDistance = Double.MAX_VALUE;
		left = 0;
		for (int y = high.getY(); y >= low.getY() && best == null; y--) {
			for (int x = low.getX(); x <= high.getX(); x++) {
				for (int z = low.getZ(); z <= high.getZ(); z++) {
					BlockPos pos = new BlockPos(x, y, z);
					if (isWork(client, pos)) {
						left++;
						double distance = eyes.distanceToSqr(Vec3.atCenterOf(pos));
						if (distance < bestDistance) {
							bestDistance = distance;
							best = pos;
						}
					}
				}
			}
		}
		return best;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (low != null) {
			canvas.box(AABB.encapsulatingFullBlocks(low, high).inflate(0.02), color.argb(), 0.05F, 0.03F);
			if (current != null) {
				canvas.throughWalls(true);
				canvas.box(new AABB(current).inflate(0.01), color.argb(), 0.22F, 0.02F);
			}
		}
	}
}
