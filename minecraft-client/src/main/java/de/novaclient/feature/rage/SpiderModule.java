package de.novaclient.feature.rage;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** Climbs walls. */
public final class SpiderModule extends Module {
	private final NumberSetting speed = number("speed", "Tempo", 0.25, 0.1, 1, 0.05);
	private final ModeSetting way = mode("way", "Wie", "Gleichmäßig", "In Sprüngen", "Nur mit Leertaste");
	private final BoolSetting sparks = bool("sparks", "Funken an der Wand", true);
	private final ThemedColor color = themedColor();
	private final BoolSetting stick = bool("stick", "An der Wand haften mit Schleichen", true);
	private final BoolSetting over = bool("over", "Oben von selbst auf die Kante", true);
	private boolean climbed;

	public SpiderModule() {
		super("spider", "Spider", Category.RAGE, "Läuft Wände hoch wie eine Spinne.");
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (player.isPassenger() || player.getAbilities().flying || player.isFallFlying()) {
			return;
		}
		Vec3 movement = player.getDeltaMovement();
		if (player.horizontalCollision && player.input.getMoveVector().lengthSquared() > 0 && (way.index() != 2 || client.options.keyJump.isDown())) {
			double up = way.index() == 1 ? (player.tickCount % 8 == 0 ? Math.min(0.42, speed.get() * 1.9) : Math.max(0, movement.y)) : speed.get();
			player.setDeltaMovement(movement.x, up, movement.z);
			climbed = true;
			if (sparks.on() && player.tickCount % 2 == 0) {
				double yaw = Math.toRadians(player.getYRot());
				ThreadLocalRandom random = ThreadLocalRandom.current();
				new Particles.Kind(Shape.SPARK).size(0.07F, 0.5F).life(14).gravity(0.010F).color(Colors.mix(color.argb(), 0xFFFFFFFF, 0.5F), color.argb())
						.add(player.getX() - Math.sin(yaw) * 0.38 + random.nextGaussian() * 0.10, player.getY() + 0.3 + random.nextDouble() * 1.1, player.getZ() + Math.cos(yaw) * 0.38 + random.nextGaussian() * 0.10, 0, -0.03, 0);
			}
		} else if (stick.on() && climbed && player.isShiftKeyDown() && !player.onGround()) {
			player.setDeltaMovement(movement.x, Math.max(0, movement.y), movement.z);
		} else if (climbed) {
			if (over.on() && !player.onGround()) {
				player.setDeltaMovement(movement.x, Math.max(movement.y, 0.18), movement.z);
			}
			climbed = false;
		}
	}
}
