package de.novaclient.feature.player;

import java.util.Locale;

import de.novaclient.fx.Marks;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.mixin.MinecraftAccessor;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Places blocks without anything to hold on to. */
public final class AirPlaceModule extends Module implements WorldEffect {
	private final NumberSetting distance = number("distance", "Entfernung", 3, 1, 4.5, 0.5);
	private final ThemedColor color = themedColor();
	private final BoolSetting hold = bool("hold", "Gedrückt halten setzt weiter", true);
	private final BoolSetting level = bool("level", "Auf derselben Höhe bleiben", false);
	private final BoolSetting measure = bool("measure", "Entfernung anzeigen", false);
	private int height;
	private int held;
	private boolean wasDown;

	public AirPlaceModule() {
		super("air_place", "Air Place", Category.PLAYER, "Setzt Blöcke mitten in die Luft (Rechtsklick), auch fortlaufend und auf gleicher Höhe, mit Vorschau.");
	}

	private BlockPos place(Minecraft client, float partialTick) {
		if (!(client.player.getMainHandItem().getItem() instanceof BlockItem) || client.hitResult != null && client.hitResult.getType() != HitResult.Type.MISS) {
			return null;
		}
		BlockPos pos = BlockPos.containing(client.player.getEyePosition(partialTick).add(client.player.getViewVector(partialTick).scale(distance.get())));
		if (level.on() && wasDown) {
			pos = pos.atY(height);
		}
		return client.level.getBlockState(pos).canBeReplaced() && !client.player.getBoundingBox().intersects(new AABB(pos)) ? pos : null;
	}

	@Override
	public void onTick(Minecraft client) {
		boolean down = client.screen == null && client.options.keyUse.isDown();
		held = down ? held + 1 : 0;
		BlockPos pos = down && (!wasDown || hold.on() && held % 4 == 0) ? place(client, 1) : null;
		if (pos != null && !wasDown) {
			height = pos.getY();
		}
		wasDown = down;
		if (pos != null) {
			client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
			client.player.swing(InteractionHand.MAIN_HAND);
			// Otherwise the same click would put a second block against the new one.
			((MinecraftAccessor) client).nova$setRightClickDelay(6);
			while (client.options.keyUse.consumeClick()) {
				// The click is used up.
			}
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		BlockPos pos = place(client, partialTick);
		if (pos != null) {
			AABB box = new AABB(pos);
			canvas.box(box, color.argb(), 0.08F + 0.03F * Mth.sin(AnimationManager.time() * 4), 0);
			Marks.corners(canvas, box, color.argb(), 0.3F);
			if (measure.on()) {
				canvas.label(box.getCenter().add(0, 0.7, 0), String.format(Locale.GERMANY, "%.1f m", box.getCenter().distanceTo(client.player.getEyePosition(partialTick))), null, color.argb());
			}
		}
	}
}
