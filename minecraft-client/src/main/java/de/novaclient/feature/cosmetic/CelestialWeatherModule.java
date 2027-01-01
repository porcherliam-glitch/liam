package de.novaclient.feature.cosmetic;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Falling stars instead of rain. Two mixins leave the normal rain out. */
public final class CelestialWeatherModule extends Module implements WorldEffect {
	private static final class Star {
		private Vec3 place;
		private final Vec3 speed;
		private final int tint;
		private final float size;

		private Star(Vec3 place, Vec3 speed, int tint, float size) {
			this.place = place;
			this.speed = speed;
			this.tint = tint;
			this.size = size;
		}
	}

	private final ModeSetting when = mode("when", "Wann", "Immer", "Nur bei Regen");
	private final NumberSetting amount = number("amount", "Menge", 6, 1, 20, 1);
	private final ThemedColor color = themedColor();
	private final List<Star> stars = new ArrayList<>();

	public CelestialWeatherModule() {
		super("celestial_weather", "Celestial Weather", Category.COSMETICS, "Sternschnuppen fallen vom Himmel, statt Regen.");
	}

	/** True if the rain of the game must not be drawn. */
	public boolean replacesRain() {
		return isEnabled();
	}

	@Override
	protected void onDisable(Minecraft client) {
		stars.clear();
	}

	@Override
	public void onTick(Minecraft client) {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		Vec3 center = client.player.position();
		if (when.index() == 0 || client.level.getRainLevel(1) > 0.2F) {
			for (int i = 0; i < amount.asInt(); i++) {
				if (random.nextInt(3) > 0) {
					continue;
				}
				double x = center.x + random.nextDouble(-28, 28);
				double z = center.z + random.nextDouble(-28, 28);
				double speed = random.nextDouble(0.55, 0.95);
				int tint = Colors.mix(color.argb(), 0xFFFFFFFF, random.nextFloat() * 0.6F);
				stars.add(new Star(new Vec3(x, center.y + random.nextDouble(12, 24), z), new Vec3(0.35 * speed, -speed, 0.2 * speed), tint, random.nextFloat() * 0.5F + 0.6F));
			}
		}
		stars.removeIf(star -> {
			star.place = star.place.add(star.speed);
			double ground = client.level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(star.place.x), Mth.floor(star.place.z));
			if (star.place.y > ground && star.place.y > center.y - 30) {
				return false;
			}
			if (star.place.distanceTo(center) < 26) {
				new Particles.Kind(Shape.SPARK).size(0.07F, 0.5F).life(18).gravity(0.02F).drag(0.92F).spin(0.2F).color(0xFFFFFFFF, star.tint).burst(star.place.x, ground + 0.1, star.place.z, 4, 0.09);
			}
			return true;
		});
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		for (Star star : stars) {
			Vec3 at = star.place.add(star.speed.scale(partialTick));
			canvas.ribbon(at.subtract(star.speed.scale(3.2)), at, 0.004F, 0.045F * star.size, Colors.fade(star.tint, 0), star.tint, 1);
			canvas.billboard(Shape.SPARK, at.x, at.y, at.z, 0.20F * star.size, AnimationManager.time(), 0xFFFFFFFF, 1, 0, 0, 0);
			canvas.glow(at.x, at.y, at.z, 0.30F * star.size, Colors.fade(star.tint, 0.6F));
		}
	}
}
