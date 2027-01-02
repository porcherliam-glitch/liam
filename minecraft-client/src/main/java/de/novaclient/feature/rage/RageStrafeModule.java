package de.novaclient.feature.rage;

import de.novaclient.Modules;
import de.novaclient.feature.combat.TargetingModule;
import de.novaclient.feature.movement.Circling;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Targets;
import de.novaclient.util.Walker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Races around the opponent, also behind the back, while the camera stays free. */
public final class RageStrafeModule extends TargetingModule implements WorldEffect {
	private final ModeSetting mode = mode("mode", "Bewegung", "Kreis", "Immer hinter den Gegner", "Unberechenbar", "Rein und raus");
	private final NumberSetting range = number("range", "Ab Entfernung", 12, 3, 40, 1);
	private final NumberSetting distance = number("distance", "Abstand (ab 3,3 trifft er dich kaum)", 3.5, 0.5, 6, 0.1);
	private final NumberSetting speed = number("speed", "Tempo (Blöcke pro Tick)", 0.42, 0.15, 1.2, 0.01);
	private final ModeSetting hop = mode("hop", "Sprünge", "Flache Hüpfer", "Normale Sprünge", "Am Boden bleiben");
	private final BoolSetting chase = bool("chase", "Weit entfernten Gegnern nachjagen", true);
	private final NumberSetting predict = number("predict", "Bewegung vorausberechnen (Ticks)", 3, 0, 10, 1);
	private final BoolSetting careful = bool("careful", "Bei wenig Leben mehr Abstand", true);
	private final BoolSetting edges = bool("edges", "Nicht über Kanten laufen", true);
	private final BoolSetting jump = bool("jump", "Nur solange du springst", false);
	private final BoolSetting aura = bool("aura", "Dasselbe Ziel wie die Rage Aura", true);
	private final BoolSetting ring = bool("ring", "Kreis zeigen", true);
	private final ThemedColor color = themedColor();
	private LivingEntity target;
	private int direction = 1;
	private int changed;
	private int phase;

	public RageStrafeModule() {
		super("rage_strafe", "Rage Strafe", Category.RAGE, "Rast um den Gegner herum oder hinter ihn. Schleichen hält an.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		super.onDisable(client);
		target = null;
	}

	/** For the test. */
	public LivingEntity target() {
		return target;
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		changed++;
		phase++;
		boolean wanted = client.screen == null && !client.options.keyShift.isDown() && !player.isFallFlying() && !player.isPassenger() && !player.getAbilities().flying
				&& (!jump.on() || client.options.keyJump.isDown());
		target = null;
		if (!wanted) {
			return;
		}
		LivingEntity hunted = aura.on() && Modules.RAGE_AURA.isEnabled() ? Modules.RAGE_AURA.target() : null;
		target = hunted != null ? hunted : pick(client, range.get(), true);
		if (target == null) {
			return;
		}
		Vec3 middle = target.position().add(Targets.movement(target).multiply(predict.get(), 0, predict.get()));
		double away = player.position().subtract(middle).horizontalDistance();
		if (!chase.on() && away > distance.get() + 4) {
			target = null;
			return;
		}
		if (player.horizontalCollision && changed > 5) {
			turn();
		}
		Vec3 way = direction(player, middle);
		if (edges.on() && player.onGround() && !Circling.isSafe(client.level, player.position(), way)) {
			turn();
			way = direction(player, middle);
			if (!Circling.isSafe(client.level, player.position(), way)) {
				return;
			}
		}
		double up = player.getDeltaMovement().y;
		if (player.isInWater()) {
			up = 0.12;
		} else if (player.onGround()) {
			boolean wall = player.horizontalCollision;
			up = wall || hop.index() == 1 ? 0.42 : hop.index() == 0 ? 0.24 : up;
		} else if (hop.index() == 0 && up < 0.05 && up > -0.35) {
			// Flat hops: down again sooner
			up -= 0.06;
		}
		double tempo = speed.get();
		player.setDeltaMovement(way.x * tempo, up, way.z * tempo);
		player.setSprinting(true);
		// The keys would only disturb.
		Walker.move(Vec3.ZERO, false, false, true);
	}

	private void turn() {
		direction = -direction;
		changed = 0;
	}

	private Vec3 direction(LocalPlayer player, Vec3 middle) {
		double radius = distance.get() + target.getBbWidth() / 2;
		if (careful.on() && player.getHealth() < 8) {
			radius = Math.max(radius, 3.6) + (8 - player.getHealth()) * 0.15;
		}
		switch (mode.index()) {
			case 1 -> {
				// The place behind the back, reached around the side that is nearer
				double yaw = Math.toRadians(target.getYHeadRot());
				double behind = Math.atan2(-Math.cos(yaw), Math.sin(yaw));
				double now = Math.atan2(player.getZ() - middle.z, player.getX() - middle.x);
				double missing = Math.atan2(Math.sin(behind - now), Math.cos(behind - now));
				if (Math.abs(missing) > 0.35) {
					direction = missing > 0 ? 1 : -1;
				} else if (changed > 4) {
					turn();
				}
			}
			case 2 -> {
				if (changed > 4 && player.getRandom().nextInt(7) == 0) {
					turn();
				}
				radius *= 0.75 + 0.5 * Math.abs(Mth.sin(phase * 0.37F));
			}
			case 3 -> radius = phase / 8 % 2 == 0 ? Math.max(0.6, radius * 0.6) : radius * 1.6;
			default -> {
			}
		}
		return Circling.way(player.position(), middle, radius, direction);
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (ring.on() && target != null) {
			Vec3 at = target.getPosition(partialTick);
			float size = (float) ((distance.get() + target.getBbWidth() / 2) / 0.9);
			float time = AnimationManager.time() * direction;
			canvas.ground(Shape.RING, at.x, at.y + 0.04, at.z, size, 0, Colors.fade(color.argb(), 0.35F), 1, 0.9F, 0.012F, 0);
			// Three arcs that run the way you run
			for (int i = 0; i < 3; i++) {
				canvas.ground(Shape.ARC, at.x, at.y + 0.045, at.z, size, time * 2.6F + i * Mth.TWO_PI / 3, color.argb(), 1, 0.9F, 0.028F, 0.16F);
			}
			if (mode.index() == 1) {
				double yaw = Math.toRadians(target.getYHeadRot());
				canvas.ground(Shape.GLOW, at.x + Math.sin(yaw) * distance.get(), at.y + 0.05, at.z - Math.cos(yaw) * distance.get(), 0.5F, 0, color.argb(), 1, 0, 0, 0);
			}
		}
	}
}
