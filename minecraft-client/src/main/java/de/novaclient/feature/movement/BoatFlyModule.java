package de.novaclient.feature.movement;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.Vec3;

public final class BoatFlyModule extends Module {
	private final NumberSetting speed = number("speed", "Tempo", 1, 0.2, 4, 0.1);
	private final NumberSetting climb = number("climb", "Steigen und Sinken", 0.4, 0.1, 1.5, 0.1);

	private final BoolSetting sink = bool("sink", "Ohne Taste langsam sinken", false);
	private final NumberSetting soft = number("soft", "Weich beschleunigen (%)", 40, 0, 95, 5);
	private final BoolSetting others = bool("others", "Auch Loren, Pferde und alles andere", false);
	private final BoolSetting glow = bool("glow", "Lichtspur unter dem Boot", true);
	private final ThemedColor color = themedColor();
	private final BoolSetting side = bool("side", "Mit A und D seitlich fliegen", true);
	private final BoolSetting only = bool("only", "Nur in der Luft, auf Wasser normal fahren", false);

	public BoatFlyModule() {
		super("boat_fly", "Boat Fly", Category.MOVEMENT, "Mit dem Boot fliegen, auf Wunsch auch mit Pferd oder Lore: Leertaste hoch, Strg runter.");
	}

	@Override
	public void onTick(Minecraft client) {
		Entity boat = client.player.getVehicle();
		if (boat == null || !others.on() && !(boat instanceof AbstractBoat)) {
			return;
		}
		if (only.on() && (boat.onGround() || boat.isInWater()) && !client.options.keyJump.isDown()) {
			return;
		}
		boolean menu = client.screen != null;
		double up = menu ? 0 : client.options.keyJump.isDown() ? climb.get() : client.options.keySprint.isDown() ? -climb.get() : sink.on() ? -0.04 : 0;
		double yaw = Math.toRadians(client.player.getYRot());
		double forward = menu ? 0 : (client.options.keyUp.isDown() ? 1 : 0) - (client.options.keyDown.isDown() ? 1 : 0);
		double left = menu || !side.on() ? 0 : (client.options.keyLeft.isDown() ? 1 : 0) - (client.options.keyRight.isDown() ? 1 : 0);
		double length = Math.max(1, Math.hypot(forward, left));
		boat.setYRot(client.player.getYRot());
		Vec3 wanted = new Vec3((-Math.sin(yaw) * forward + Math.cos(yaw) * left) / length * speed.get(), up, (Math.cos(yaw) * forward + Math.sin(yaw) * left) / length * speed.get());
		boat.setDeltaMovement(boat.getDeltaMovement().lerp(wanted, 1 - soft.get() / 100));
		if (glow.on() && !boat.onGround() && !boat.isInWater()) {
			ThreadLocalRandom random = ThreadLocalRandom.current();
			new Particles.Kind(Shape.GLOW).size(0.16F, 0.4F).life(20).gravity(0.002F).drag(0.9F).color(Colors.mix(color.argb(), 0xFFFFFFFF, 0.4F), color.argb())
					.add(boat.getX() + random.nextGaussian() * 0.35, boat.getY() - 0.05, boat.getZ() + random.nextGaussian() * 0.35, 0, -0.03, 0);
		}
	}
}
