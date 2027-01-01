package de.novaclient.feature.render;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The path of everything you can shoot or throw, and where it lands. */
public final class TrajectoriesModule extends Module implements WorldEffect {
	private final BoolSetting label = bool("label", "Entfernung anzeigen", true);
	private final BoolSetting throwables = bool("throwables", "Schneebälle, Eier, Tränke und Windkugeln", true);
	private final BoolSetting trident = bool("trident", "Dreizack", true);
	private final BoolSetting offhand = bool("offhand", "Auch zweite Hand", true);
	private final NumberSetting thickness = number("thickness", "Dicke (%)", 100, 30, 300, 10);
	private final ColorSetting pathColor = color("path_color", "Farbe der Linie", 0xFF66DDFF, true);
	private final ColorSetting hitColor = color("hit_color", "Farbe am Ziel", 0xFFFF5555, true);

	public TrajectoriesModule() {
		super("trajectories", "Trajectories", Category.RENDER, "Zeigt die Flugbahn von Pfeilen und Perlen.");
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		LocalPlayer player = client.player;
		ItemStack stack = player.isUsingItem() ? player.getUseItem() : player.getMainHandItem();
		if (offhand.on() && !player.isUsingItem() && !flies(stack)) {
			stack = player.getOffhandItem();
		}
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
		} else if (stack.is(Items.ENDER_PEARL) || throwables.on() && (stack.is(Items.SNOWBALL) || stack.is(Items.EGG))) {
			speed = 1.5;
			gravity = 0.03;
		} else if (throwables.on() && (stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION))) {
			speed = 0.5;
			gravity = 0.05;
		} else if (throwables.on() && stack.is(Items.EXPERIENCE_BOTTLE)) {
			speed = 0.7;
			gravity = 0.07;
		} else if (throwables.on() && stack.is(Items.WIND_CHARGE)) {
			speed = 1.5;
			gravity = 0;
		} else if (trident.on() && stack.is(Items.TRIDENT) && player.isUsingItem()) {
			speed = 2.5;
			gravity = 0.05;
		} else {
			return;
		}
		if (speed < 0.3) {
			return;
		}
		Vec3 position = player.getEyePosition(partialTick).subtract(0, 0.1, 0);
		Vec3 velocity = player.getViewVector(partialTick).scale(speed);
		double yaw = Math.toRadians(player.getViewYRot(partialTick));
		// The line starts at the hand and joins the real path after a few blocks.
		Vec3 hand = new Vec3(-Math.cos(yaw) * 0.28, -0.14, -Math.sin(yaw) * 0.28);
		float time = AnimationManager.time();
		for (int step = 0; step < 140; step++) {
			Vec3 next = position.add(velocity);
			BlockHitResult hit = client.level.clip(new ClipContext(position, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
			Vec3 end = hit.getType() == HitResult.Type.MISS ? next : hit.getLocation();
			Entity target = entityBetween(client, position, end);
			if (target != null) {
				end = target.getBoundingBox().inflate(0.3).clip(position, end).orElse(end);
			}
			float width = (float) Math.max(0.022, canvas.distance(end.x, end.y, end.z) * 0.0022) * thickness.asFloat() / 100;
			Vec3 from = position.add(hand.scale(Math.max(0, 1 - step / 6.0)));
			Vec3 to = end.add(hand.scale(Math.max(0, 1 - (step + 1) / 6.0)));
			// Light runs along the line.
			float run = 0.55F + 0.45F * Mth.sin(step * 0.55F - time * 9);
			int color = Colors.fade(pathColor.argb(), Math.min(1, step / 4F) * run);
			canvas.ribbon(from, to, width, width, color, color, 0.8F);
			if (target != null) {
				canvas.throughWalls(true);
				canvas.box(target.getBoundingBox().inflate(0.06), hitColor.argb(), 0.18F, 0.018F);
				mark(canvas, player, end, target.getDisplayName().getString());
				return;
			}
			if (hit.getType() != HitResult.Type.MISS) {
				canvas.throughWalls(true);
				float size = (float) Math.max(0.42, canvas.distance(end.x, end.y, end.z) * 0.02);
				canvas.decal(Shape.RUNE, end, hit.getDirection(), size, 0, hitColor.argb(), 1, 0, 0, time * 1.2F);
				canvas.decal(Shape.SHOCKWAVE, end, hit.getDirection(), size * 1.7F, 0, Colors.fade(hitColor.argb(), 1 - time % 1), 1, time % 1 * 0.9F, 0, 0);
				canvas.glow(end.x, end.y, end.z, size * 0.5F, hitColor.argb());
				mark(canvas, player, end, null);
				return;
			}
			position = next;
			velocity = velocity.scale(0.99).subtract(0, gravity, 0);
		}
	}

	private static boolean flies(ItemStack stack) {
		return stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem || stack.is(Items.ENDER_PEARL) || stack.is(Items.SNOWBALL) || stack.is(Items.EGG)
				|| stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION) || stack.is(Items.EXPERIENCE_BOTTLE) || stack.is(Items.WIND_CHARGE) || stack.is(Items.TRIDENT);
	}

	private void mark(WorldCanvas canvas, LocalPlayer player, Vec3 end, String name) {
		if (label.on()) {
			String meters = Math.round(player.position().distanceTo(end)) + " m";
			canvas.label(end.add(0, 0.9, 0), name == null ? meters : name, name == null ? null : meters, hitColor.argb());
		}
	}

	private static Entity entityBetween(Minecraft client, Vec3 from, Vec3 to) {
		Entity best = null;
		double bestDistance = Double.MAX_VALUE;
		for (Entity entity : client.level.getEntities(client.player, new AABB(from, to).inflate(1), entity -> entity instanceof LivingEntity && entity.isAlive())) {
			Vec3 hit = entity.getBoundingBox().inflate(0.3).clip(from, to).orElse(null);
			if (hit != null && hit.distanceToSqr(from) < bestDistance) {
				best = entity;
				bestDistance = hit.distanceToSqr(from);
			}
		}
		return best;
	}
}
