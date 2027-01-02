package de.novaclient.feature.render;

import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Flies the camera around while your character stays where it is. */
public final class FreecamModule extends Module implements WorldEffect {
	private final NumberSetting speed = number("speed", "Tempo", 0.6, 0.2, 3.0, 0.2);
	private final NumberSetting climb = number("climb", "Steigen und Sinken (%)", 100, 20, 200, 10);
	private final NumberSetting glide = number("glide", "Weiches Gleiten (%)", 60, 0, 95, 5);
	private final NumberSetting fast = number("fast", "Mit Sprint schneller (x)", 2, 1, 6, 0.5);
	private final BoolSetting wheel = bool("wheel", "Mausrad ändert das Tempo", true);
	private final BoolSetting self = bool("self", "Deine Figur markieren", true);
	private final BoolSetting hurt = bool("hurt", "Aus, wenn du Schaden bekommst", true);
	private double faster = 1;
	private Vec3 momentum = Vec3.ZERO;
	private Vec3 previous = Vec3.ZERO;
	private Vec3 position = Vec3.ZERO;
	private ClientLevel level;

	public FreecamModule() {
		super("freecam", "Freecam", Category.RENDER, "Kamera frei bewegen, deine Figur bleibt stehen. Das Mausrad ändert das Tempo.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		if (client.player != null) {
			level = client.level;
			position = client.player.getEyePosition();
			previous = position;
			momentum = Vec3.ZERO;
			faster = 1;
		}
	}

	@Override
	public void alwaysTick(Minecraft client) {
		// Never stay in free camera after a world change or death.
		if (isEnabled() && (client.player == null || client.level != level || client.player.isDeadOrDying())) {
			setEnabled(false);
		}
	}

	@Override
	public void onTick(Minecraft client) {
		previous = position;
		if (hurt.on() && client.player.hurtTime > 0) {
			setEnabled(false);
			return;
		}
		double yaw = Math.toRadians(client.player.getYRot());
		Vec3 forward = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
		Vec3 left = new Vec3(forward.z, 0, -forward.x);
		Vec3 movement = Vec3.ZERO;
		boolean play = client.screen == null;
		if (play && client.options.keyUp.isDown()) {
			movement = movement.add(forward);
		}
		if (play && client.options.keyDown.isDown()) {
			movement = movement.subtract(forward);
		}
		if (play && client.options.keyLeft.isDown()) {
			movement = movement.add(left);
		}
		if (play && client.options.keyRight.isDown()) {
			movement = movement.subtract(left);
		}
		if (play && client.options.keyJump.isDown()) {
			movement = movement.add(0, climb.get() / 100, 0);
		}
		if (play && client.options.keyShift.isDown()) {
			movement = movement.add(0, -climb.get() / 100, 0);
		}
		Vec3 wanted = movement.scale(speed.get() * faster * (client.options.keySprint.isDown() ? fast.get() : 1));
		momentum = wanted.lerp(momentum, glide.get() / 100);
		position = position.add(momentum);
	}

	public Vec3 cameraPosition(float partialTick) {
		return previous.lerp(position, partialTick);
	}

	/** Called by the mouse mixin. Returns true if the wheel was used. */
	public boolean onScroll(double amount) {
		if (!isEnabled() || !wheel.on() || amount == 0) {
			return false;
		}
		faster = Mth.clamp(faster * (amount > 0 ? 1.25 : 0.8), 0.1, 12);
		return true;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (!self.on()) {
			return;
		}
		Vec3 feet = client.player.getPosition(partialTick);
		double away = canvas.distance(feet.x, feet.y + 1, feet.z);
		if (away < 3) {
			return;
		}
		int tint = ThemeManager.accent(0);
		canvas.throughWalls(true);
		canvas.label(feet.add(0, client.player.getBbHeight() + 0.7, 0), "Du", Math.round(away) + " m  ·  " + Math.round(client.player.getHealth()) + " Leben", tint);
		canvas.ground(Shape.RING, feet.x, feet.y + 0.05, feet.z, 1.1F, 0, tint, 1, 0.8F, 0.05F, 0);
		canvas.beam(feet.x, feet.y, feet.z, (float) Math.max(0.12, away * 0.004), 12, Colors.fade(tint, 0.4F), AnimationManager.time() * 0.4F);
		canvas.throughWalls(false);
	}
}
