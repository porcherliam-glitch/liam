package de.novaclient.feature.finder;

import java.util.HashMap;
import java.util.Map;

import de.novaclient.fx.Marks;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Shows where blocks change although nobody is to be seen: doors, pistons, farms. */
public final class MotionScannerModule extends Module implements WorldEffect {
	private final NumberSetting nearest = number("nearest", "Erst ab Entfernung", 12, 0, 64, 4);
	private final NumberSetting seconds = number("seconds", "Merken (Sek.)", 30, 5, 300, 5);
	private final NumberSetting most = number("most", "Höchstens so viele", 300, 50, 2000, 50);
	private final BoolSetting tracers = bool("tracers", "Linien dorthin", false);
	private final ThemedColor color = themedColor();
	private final BoolSetting names = bool("names", "Dazuschreiben, was sich bewegt", true);
	private final BoolSetting often = bool("often", "Orte, die sich oft ändern, heller", true);
	private final Map<BlockPos, Integer> changes = new HashMap<>();
	private final Map<BlockPos, Integer> times = new HashMap<>();
	private final Map<BlockPos, String> kinds = new HashMap<>();

	public MotionScannerModule() {
		super("motion_scanner", "Motion Scanner", Category.FINDER, "Zeigt durch Wände, wo sich Blöcke verändern (Türen, Kolben, Farmen).");
	}

	@Override
	protected void onDisable(Minecraft client) {
		changes.clear();
		times.clear();
		kinds.clear();
	}

	/** Called for every change the server reports. */
	public void onChange(BlockPos pos, BlockState now) {
		Minecraft client = Minecraft.getInstance();
		if (!isEnabled() || client.level == null || changes.size() > most.asInt()) {
			return;
		}
		BlockState before = client.level.getBlockState(pos);
		// Water, grass and leaves change by themselves.
		if (before.getBlock() != now.getBlock() && (!before.getFluidState().isEmpty() || !now.getFluidState().isEmpty()) || before.is(BlockTags.LEAVES) || before.is(BlockTags.DIRT)
				|| before == now) {
			return;
		}
		if (client.player.position().distanceTo(Vec3.atCenterOf(pos)) >= nearest.get()) {
			changes.put(pos.immutable(), seconds.asInt() * 20);
			times.merge(pos.immutable(), 1, Integer::sum);
			BlockState what = before.isAir() ? now : before;
			kinds.put(pos.immutable(), what.getBlock() instanceof DoorBlock || what.getBlock() instanceof TrapDoorBlock ? "Tür" : what.getBlock() instanceof FenceGateBlock ? "Tor"
					: what.is(Blocks.PISTON) || what.is(Blocks.STICKY_PISTON) || what.is(Blocks.PISTON_HEAD) || what.is(Blocks.MOVING_PISTON) ? "Kolben" : what.getBlock() instanceof CropBlock ? "Feld"
							: what.getBlock() instanceof RedStoneWireBlock || what.getBlock() instanceof DiodeBlock ? "Redstone" : before.isAir() ? "Gesetzt" : now.isAir() ? "Abgebaut" : what.getBlock().getName().getString());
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
		times.keySet().retainAll(changes.keySet());
		kinds.keySet().retainAll(changes.keySet());
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		canvas.throughWalls(true);
		changes.forEach((pos, left) -> {
			float age = (float) left / (seconds.asInt() * 20);
			int count = times.getOrDefault(pos, 1);
			int tint = often.on() ? Colors.mix(color.argb(), 0xFFFFC857, Mth.clamp((count - 1) / 8F, 0, 1)) : color.argb();
			AABB box = new AABB(pos);
			canvas.box(box, Colors.fade(tint, 0.25F + 0.75F * age), 0.10F + 0.02F * Math.min(8, count), 0);
			Marks.corners(canvas, box, Colors.fade(tint, 0.25F + 0.75F * age), 0.28F);
			if (names.on() && (count > 2 || age > 0.85F)) {
				canvas.label(box.getCenter().add(0, 0.65, 0), kinds.getOrDefault(pos, ""), count > 1 ? count + "-mal" : null, tint);
			}
			if (tracers.on()) {
				canvas.tracer(Vec3.atCenterOf(pos), 1, Colors.fade(color.argb(), 0.5F * age));
			}
			float pulse = (seconds.asInt() * 20 - left + partialTick) / 30;
			if (pulse < 1) {
				canvas.billboard(Shape.RING, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2.5F, 0, Colors.fade(color.argb(), 1 - pulse), 1, pulse * 0.9F, 0.03F, 0);
			}
		});
	}
}
