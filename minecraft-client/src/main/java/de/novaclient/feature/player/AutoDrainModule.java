package de.novaclient.feature.player;

import de.novaclient.fx.Marks;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Rotations;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Removes water or lava around you. */
public final class AutoDrainModule extends Module implements WorldEffect {
	private final ModeSetting way = mode("way", "Womit", "Eimer", "Blöcke", "Schwamm");
	private final BoolSetting lava = bool("lava", "Auch Lava", false);
	private final NumberSetting range = number("range", "Umkreis", 4, 2, 5, 0.5);
	private final NumberSetting delay = number("delay", "Pause (Ticks)", 1, 0, 10, 1);
	private final BoolSetting show = bool("show", "Nächste Quelle zeigen", true);
	private final ThemedColor color = themedColor();
	private BlockPos shown;
	private int drained;
	private int wait;

	public AutoDrainModule() {
		super("auto_drain", "Auto Drain", Category.PLAYER, "Entfernt Wasser um dich mit Eimern, Blöcken oder Schwämmen.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (--wait > 0 || client.screen != null) {
			return;
		}
		Vec3 eyes = client.player.getEyePosition();
		BlockPos center = BlockPos.containing(eyes);
		int radius = (int) Math.ceil(range.get());
		BlockPos best = null;
		Vec3 aim = null;
		double bestDistance = range.get();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
			FluidState fluid = client.level.getFluidState(pos);
			double distance = eyes.distanceTo(Vec3.atCenterOf(pos));
			if (fluid.isSource() && distance < bestDistance && client.level.getBlockState(pos).canBeReplaced() && (fluid.is(FluidTags.WATER) || lava.on())) {
				Vec3 point = way.index() == 0 ? visiblePoint(client, pos) : Vec3.atCenterOf(pos);
				if (point != null) {
					best = pos.immutable();
					aim = point;
					bestDistance = distance;
				}
			}
		}
		if (best == null) {
			if (drained > 0 && shown != null) {
				Toasts.success(name(), "Trocken: " + drained + " Quellen entfernt");
			}
			shown = null;
			drained = 0;
			return;
		}
		if (!best.equals(shown)) {
			drained++;
		}
		shown = best;
		wait = delay.asInt() + 1;
		if (way.index() == 0) {
			int slot = Hotbar.find(client, stack -> stack.is(Items.BUCKET));
			if (slot >= 0) {
				float[] rotation = Rotations.to(client.player, aim);
				Hotbar.useLooking(client, slot, rotation[0], rotation[1]);
			}
		} else {
			Hotbar.place(client, best, way.index() == 1 ? Hotbar.blocks(client) : Hotbar.find(client, stack -> stack.is(Items.SPONGE)));
		}
	}

	/** A place to aim at so that the bucket really meets this block, or null. */
	private static Vec3 visiblePoint(Minecraft client, BlockPos pos) {
		Vec3 eyes = client.player.getEyePosition();
		for (double height : new double[] {0.86, 0.5, 0.1}) {
			for (double side : new double[] {0.5, 0.85, 0.15}) {
				Vec3 point = new Vec3(pos.getX() + side, pos.getY() + height, pos.getZ() + side);
				Vec3 end = eyes.add(point.subtract(eyes).normalize().scale(client.player.blockInteractionRange()));
				BlockHitResult hit = client.level.clip(new ClipContext(eyes, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, client.player));
				if (hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos)) {
					return point;
				}
			}
		}
		return null;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (show.on() && shown != null) {
			AABB box = new AABB(shown).contract(0, 0.12, 0);
			canvas.throughWalls(true);
			canvas.box(box, color.argb(), 0.16F, 0);
			Marks.corners(canvas, box, color.argb(), 0.3F);
		}
	}
}
