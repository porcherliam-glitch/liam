package de.novaclient.feature.player;

import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.mixin.MinecraftAccessor;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
	private boolean wasDown;

	public AirPlaceModule() {
		super("air_place", "Air Place", Category.PLAYER, "Setzt Blöcke mitten in die Luft (Rechtsklick).");
	}

	private BlockPos place(Minecraft client, float partialTick) {
		if (!(client.player.getMainHandItem().getItem() instanceof BlockItem) || client.hitResult != null && client.hitResult.getType() != HitResult.Type.MISS) {
			return null;
		}
		BlockPos pos = BlockPos.containing(client.player.getEyePosition(partialTick).add(client.player.getViewVector(partialTick).scale(distance.get())));
		return client.level.getBlockState(pos).canBeReplaced() ? pos : null;
	}

	@Override
	public void onTick(Minecraft client) {
		boolean down = client.screen == null && client.options.keyUse.isDown();
		BlockPos pos = down && !wasDown ? place(client, 1) : null;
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
			canvas.box(new AABB(pos), color.argb(), 0.10F, 0.022F);
		}
	}
}
