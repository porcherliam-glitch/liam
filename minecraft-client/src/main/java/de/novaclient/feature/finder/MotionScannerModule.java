package de.novaclient.feature.finder;

import java.util.HashMap;
import java.util.Map;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Shows where blocks change although nobody is to be seen: doors, pistons, farms. */
public final class MotionScannerModule extends Module implements WorldEffect {
	private static final int LIFETIME = 600;

	private final NumberSetting nearest = number("nearest", "Erst ab Entfernung", 12, 0, 64, 4);
	private final ThemedColor color = themedColor();
	private final Map<BlockPos, Integer> changes = new HashMap<>();

	public MotionScannerModule() {
		super("motion_scanner", "Motion Scanner", Category.FINDER, "Zeigt durch Wände, wo sich Blöcke verändern (Türen, Kolben, Farmen).");
	}

	@Override
	protected void onDisable(Minecraft client) {
		changes.clear();
	}

	/** Called for every change the server reports. */
	public void onChange(BlockPos pos, BlockState now) {
		Minecraft client = Minecraft.getInstance();
		if (!isEnabled() || client.level == null || changes.size() > 300) {
			return;
		}
		BlockState before = client.level.getBlockState(pos);
		// Water, grass and leaves change by themselves.
		if (before.getBlock() != now.getBlock() && (!before.getFluidState().isEmpty() || !now.getFluidState().isEmpty()) || before.is(BlockTags.LEAVES) || before.is(BlockTags.DIRT)
				|| before == now) {
			return;
		}
		if (client.player.position().distanceTo(Vec3.atCenterOf(pos)) >= nearest.get()) {
			changes.put(pos.immutable(), LIFETIME);
		}
	}

	/** For the test. */
	public int count() {
		return changes.size();
	}

	@Override
	public void onTick(Minecraft client) {
		changes.replaceAll((pos, left) -> left - 1);
		changes.values().removeIf(left -> left <= 0);
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		canvas.throughWalls(true);
		changes.forEach((pos, left) -> {
			float age = (float) left / LIFETIME;
			canvas.box(new AABB(pos), Colors.fade(color.argb(), 0.25F + 0.75F * age), 0.16F, 0.02F);
			float pulse = (LIFETIME - left + partialTick) / 30;
			if (pulse < 1) {
				canvas.billboard(Shape.RING, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2.5F, 0, Colors.fade(color.argb(), 1 - pulse), 1, pulse * 0.9F, 0.03F, 0);
			}
		});
	}
}
