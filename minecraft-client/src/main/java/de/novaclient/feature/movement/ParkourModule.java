package de.novaclient.feature.movement;

import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.util.Walker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public final class ParkourModule extends Module implements WorldEffect {
	private final NumberSetting reach = number("reach", "So weit vor der Kante (Blöcke)", 0, 0, 0.5, 0.05);
	private final NumberSetting deep = number("deep", "Nur ab dieser Tiefe (Blöcke)", 1, 1, 10, 1);
	private final BoolSetting sprinting = bool("sprinting", "Nur beim Sprinten", false);
	private final BoolSetting sprint = bool("sprint", "Beim Absprung sprinten", true);

	private final BoolSetting safe = bool("safe", "Nur springen, wenn drüben etwas ist", true);
	private final BoolSetting hold = bool("hold", "Sonst an der Kante stehen bleiben", true);
	private final BoolSetting show = bool("show", "Landeplatz zeigen", true);
	private final ThemedColor color = themedColor();
	private Vec3 landing;
	private float landingAt = -100;

	public ParkourModule() {
		super("parkour", "Auto Parkour", Category.MOVEMENT, "Springt an Kanten von selbst ab, prüft vorher, ob du drüben landest, und zeigt den Landeplatz.");
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (!player.onGround() || player.isShiftKeyDown() || player.input.getMoveVector().lengthSquared() == 0 || sprinting.on() && !player.isSprinting()) {
			return;
		}
		Vec3 movement = player.getDeltaMovement().multiply(1, 0, 1);
		Vec3 ahead = movement.length() < 1.0E-4 ? movement : movement.add(movement.normalize().scale(reach.get()));
		// Nothing below the next step: this is the edge.
		AABB next = player.getBoundingBox().move(ahead).deflate(0.001);
		if (client.level.noCollision(player, next.expandTowards(0, -(deep.get() - 0.4), 0))) {
			if (safe.on()) {
				Vec3 end = simulate(client, player, sprint.on() || player.isSprinting());
				if (end == null) {
					if (hold.on()) {
						player.setDeltaMovement(0, player.getDeltaMovement().y, 0);
						Walker.move(Vec3.ZERO, false, true, false);
					}
					return;
				}
				landing = end;
				landingAt = AnimationManager.time();
			}
			if (sprint.on() && player.input.hasForwardImpulse()) {
				player.setSprinting(true);
			}
			player.jumpFromGround();
		}
	}

	/** Flies the jump in thought. Returns the place where it ends, or null if there is nothing. */
	private static Vec3 simulate(Minecraft client, LocalPlayer player, boolean sprints) {
		double yaw = Math.toRadians(player.getYRot());
		Vec3 movement = player.getDeltaMovement().multiply(1, 0, 1).add(0, 0.42, 0);
		if (sprints) {
			movement = movement.add(-Math.sin(yaw) * 0.2, 0, Math.cos(yaw) * 0.2);
		}
		Vec2 keys = player.input.getMoveVector();
		Vec3 push = new Vec3(keys.x * Math.cos(yaw) - keys.y * Math.sin(yaw), 0, keys.y * Math.cos(yaw) + keys.x * Math.sin(yaw)).scale(sprints ? 0.026 : 0.02);
		Vec3 place = player.position();
		double start = place.y;
		for (int tick = 0; tick < 40; tick++) {
			movement = movement.add(push);
			Vec3 next = place.add(movement);
			AABB body = player.getDimensions(player.getPose()).makeBoundingBox(next).deflate(1.0E-4);
			if (!client.level.noCollision(player, body)) {
				boolean falls = movement.y < 0 && client.level.noCollision(player, body.move(0, -movement.y + 0.05, 0));
				return falls ? new Vec3(next.x, Particles.ground(next.x, place.y + 0.2, next.z), next.z) : null;
			}
			place = next;
			if (place.y < start - 3.2) {
				return null;
			}
			movement = new Vec3(movement.x * 0.91, (movement.y - 0.08) * 0.98, movement.z * 0.91);
		}
		return null;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		float fade = 1 - (AnimationManager.time() - landingAt) / 0.9F;
		if (show.on() && landing != null && fade > 0) {
			canvas.ground(Shape.RING, landing.x, landing.y + 0.04, landing.z, 0.65F, 0, Colors.fade(color.argb(), fade), 1, 0.6F + 0.3F * (1 - fade), 0.07F, 0);
			canvas.ground(Shape.GLOW, landing.x, landing.y + 0.03, landing.z, 0.7F, 0, Colors.fade(color.argb(), 0.5F * fade), 1, 0, 0, 0);
		}
	}
}
