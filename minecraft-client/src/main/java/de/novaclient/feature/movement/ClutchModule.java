package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Rotations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Catches you when you fall off: with a block at a wall or with an ender pearl. */
public final class ClutchModule extends Module {
	private final NumberSetting height = number("height", "Ab Fallhöhe", 3, 2, 10, 0.5);
	private final BoolSetting pearl = bool("pearl", "Sonst Enderperle werfen", true);
	private int wait;

	public ClutchModule() {
		super("clutch", "Clutch", Category.MOVEMENT, "Rettet dich beim Fallen ins Leere mit Blöcken oder einer Perle.");
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (--wait > 0 || player.onGround() || player.isFallFlying() || player.isInWater() || player.fallDistance < height.get() || player.getAbilities().flying) {
			return;
		}
		// Ground below that does not kill needs no help.
		double deep = Math.max(4, player.getHealth() - player.fallDistance);
		if (client.level.clip(new ClipContext(player.position(), player.position().subtract(0, deep, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player))
				.getType() != HitResult.Type.MISS) {
			return;
		}
		int ahead = (int) Math.ceil(-player.getDeltaMovement().y);
		for (int down = 1; down <= ahead + 1; down++) {
			if (Hotbar.place(client, BlockPos.containing(player.getX(), player.getY() - down, player.getZ()), Hotbar.blocks(client))) {
				return;
			}
		}
		int slot = pearl.on() ? Hotbar.find(client, stack -> stack.is(Items.ENDER_PEARL)) : -1;
		BlockPos place = slot < 0 ? null : landing(client);
		if (place != null) {
			float[] rotation = Rotations.toThrow(player, Vec3.atBottomCenterOf(place.above()), 1.5, 0.03);
			if (rotation != null) {
				Hotbar.useLooking(client, slot, rotation[0], rotation[1]);
				wait = 40;
			}
		}
	}

	/** The nearest place to stand on. */
	private static BlockPos landing(Minecraft client) {
		BlockPos center = client.player.blockPosition();
		BlockPos best = null;
		double bestDistance = Double.MAX_VALUE;
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-20, -6, -20), center.offset(20, 14, 20))) {
			double distance = pos.distSqr(center);
			if (distance < bestDistance && !client.level.getBlockState(pos).getCollisionShape(client.level, pos).isEmpty() && client.level.isEmptyBlock(pos.above())
					&& client.level.isEmptyBlock(pos.above(2))) {
				best = pos.immutable();
				bestDistance = distance;
			}
		}
		return best;
	}
}
