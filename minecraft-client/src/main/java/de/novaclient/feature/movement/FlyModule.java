package de.novaclient.feature.movement;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public final class FlyModule extends Module {
	private static final float NORMAL_SPEED = 0.05F;

	private final ModeSetting type = mode("type", "Art", "Kreativ", "Direkt steuern", "Gleiten");
	private final NumberSetting speed = number("speed", "Tempo", 1.0, 0.2, 10.0, 0.1);
	private final NumberSetting climb = number("climb", "Steigen und Sinken", 1.0, 0.2, 5.0, 0.1);
	private final NumberSetting glide = number("glide", "Sinken beim Gleiten (Blöcke/s)", 1, 0.1, 6, 0.1);
	private final NumberSetting fast = number("fast", "Mit Strg schneller (x)", 1, 1, 5, 0.5);
	private final NumberSetting soft = number("soft", "Weich anfahren und bremsen (%)", 0, 0, 95, 5);
	private final BoolSetting light = bool("light", "Licht unter den Füßen", true);
	private final BoolSetting hurt = bool("hurt", "Aus, wenn du getroffen wirst", false);
	private final BoolSetting stop = bool("stop", "Sofort anhalten beim Loslassen", false);
	private final BoolSetting kick = bool("kick", "Kleine Sinkflüge (sonst werfen dich viele Server raus)", false);

	public FlyModule() {
		super("fly", "Fly", Category.MOVEMENT, "Fliegen wie im Kreativmodus (doppelt Leertaste), weich gesteuert und mit Licht unter den Füßen.");
		glide.showIf(() -> type.index() == 2);
		stop.showIf(() -> type.index() == 0);
		soft.showIf(() -> type.index() > 0);
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		if (client.player != null) {
			client.player.getAbilities().mayfly = true;
			client.player.getAbilities().flying = true;
		}
	}

	@Override
	public void onTick(Minecraft client) {
		Abilities abilities = client.player.getAbilities();
		abilities.mayfly = true;
		abilities.setFlyingSpeed(NORMAL_SPEED * speed.asFloat() * (client.options.keySprint.isDown() ? fast.asFloat() : 1));
		if (hurt.on() && client.player.hurtTime > 0) {
			setEnabled(false);
			return;
		}
		if (light.on() && abilities.flying && !client.player.onGround()) {
			ThreadLocalRandom random = ThreadLocalRandom.current();
			int tint = ThemeManager.accentWave(AnimationManager.time() * 2);
			new Particles.Kind(Shape.GLOW).size(0.10F, 0.4F).life(16).gravity(0.003F).drag(0.88F).color(Colors.mix(tint, 0xFFFFFFFF, 0.5F), tint)
					.add(client.player.getX() + random.nextGaussian() * 0.14, client.player.getY(), client.player.getZ() + random.nextGaussian() * 0.14, 0, -0.05, 0);
		}
		if (!abilities.flying || client.screen != null) {
			return;
		}
		Vec3 movement = client.player.getDeltaMovement();
		double up = (client.options.keyJump.isDown() ? 1 : 0) - (client.options.keyShift.isDown() ? 1 : 0);
		double y = up == 0 ? stop.on() || type.index() == 1 ? 0 : movement.y : up * 0.375 * climb.get();
		if (kick.on() && client.player.tickCount % 40 == 0) {
			y = -0.04;
		}
		if (type.index() == 2 && up == 0) {
			y = -glide.get() / 20;
		}
		if (type.index() > 0) {
			// Every key is a fixed speed: no drifting at all.
			Vec2 input = client.player.input.getMoveVector();
			double tempo = input.lengthSquared() == 0 ? 0 : 0.55 * speed.get() * (client.options.keySprint.isDown() ? fast.get() : 1);
			double yaw = Math.toRadians(client.player.getYRot()) - Math.atan2(input.x, input.y);
			Vec3 wanted = new Vec3(-Math.sin(yaw) * tempo, y, Math.cos(yaw) * tempo);
			client.player.setDeltaMovement(soft.get() == 0 ? wanted : movement.lerp(wanted, 1 - soft.get() / 100));
			return;
		}
		boolean still = stop.on() && client.player.input.getMoveVector().lengthSquared() == 0;
		client.player.setDeltaMovement(still ? 0 : movement.x, y, still ? 0 : movement.z);
	}

	@Override
	protected void onDisable(Minecraft client) {
		if (client.player == null) {
			return;
		}
		Abilities abilities = client.player.getAbilities();
		abilities.setFlyingSpeed(NORMAL_SPEED);
		if (!client.player.isCreative() && !client.player.isSpectator()) {
			abilities.mayfly = false;
			abilities.flying = false;
		}
	}
}
