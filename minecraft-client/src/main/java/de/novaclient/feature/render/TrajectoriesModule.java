package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.WorldOverlay;
import de.novaclient.setting.ColorSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class TrajectoriesModule extends Module implements WorldOverlay {
	private final ColorSetting pathColor = color("path_color", "Farbe der Linie", 0xFF66DDFF, true);
	private final ColorSetting hitColor = color("hit_color", "Farbe am Ziel", 0xFFFF5555, true);

	public TrajectoriesModule() {
		super("trajectories", "Trajectories", Category.RENDER, "Zeigt die Flugbahn von Pfeilen und Perlen.");
	}

	@Override
	public void renderWorld(Minecraft client, float partialTick) {
		LocalPlayer player = client.player;
		ItemStack stack = player.getMainHandItem();
		double speed;
		double gravity;
		if (stack.getItem() instanceof BowItem) {
			if (!player.isUsingItem()) {
				return;
			}
			speed = 3.0 * BowItem.getPowerForTime(player.getTicksUsingItem());
			gravity = 0.05;
		} else if (stack.getItem() instanceof CrossbowItem) {
			speed = 3.15;
			gravity = 0.05;
		} else if (stack.is(Items.ENDER_PEARL) || stack.is(Items.SNOWBALL) || stack.is(Items.EGG)) {
			speed = 1.5;
			gravity = 0.03;
		} else {
			return;
		}
		if (speed < 0.3) {
			return;
		}
		Vec3 position = player.getEyePosition(partialTick).subtract(0, 0.1, 0);
		Vec3 velocity = player.getViewVector(partialTick).scale(speed);
		for (int step = 0; step < 120; step++) {
			Vec3 next = position.add(velocity);
			BlockHitResult hit = client.level.clip(new ClipContext(position, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
			Vec3 end = hit.getType() == HitResult.Type.MISS ? next : hit.getLocation();
			// The first piece would cover the crosshair.
			if (step > 0) {
				Gizmos.line(position, end, pathColor.argb(), 2.0F);
			}
			if (hit.getType() != HitResult.Type.MISS) {
				Gizmos.cuboid(new AABB(end, end).inflate(0.2), GizmoStyle.stroke(hitColor.argb(), 2.0F)).setAlwaysOnTop();
				return;
			}
			position = next;
			velocity = velocity.scale(0.99).subtract(0, gravity, 0);
		}
	}
}
