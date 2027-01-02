package de.novaclient.feature.cosmetic;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Model3d;
import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.fx.SoundFx;
import de.novaclient.fx.Sparkle;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Falling stars and other things instead of rain. Two mixins leave the normal rain out. */
public final class CelestialWeatherModule extends Module implements WorldEffect {
	private static final class Star {
		private Vec3 place;
		private final Vec3 speed;
		private final int tint;
		private final float size;
		private final float seed;
		private int age;

		private Star(Vec3 place, Vec3 speed, int tint, float size, float seed) {
			this.place = place;
			this.speed = speed;
			this.tint = tint;
			this.size = size;
			this.seed = seed;
		}
	}

	private record Splash(Vec3 place, float start, float size, int tint) {
	}

	private final ModeSetting kind = mode("kind", "Was fällt", "Sternschnuppen", "Meteore mit Einschlag", "Leuchtender Regen", "Kirschblüten", "Goldregen", "Kristalle", "Herzen", "Federn");
	private final ModeSetting when = mode("when", "Wann", "Immer", "Nur bei Regen");
	private final NumberSetting amount = number("amount", "Menge", 6, 1, 20, 1);
	private final NumberSetting range = number("range", "Umkreis (Blöcke)", 20, 8, 48, 4);
	private final BoolSetting sounds = bool("sounds", "Meteore grollen leise", true);
	private final ThemedColor color = themedColor();
	private final List<Star> stars = new ArrayList<>();
	private final List<Splash> splashes = new ArrayList<>();
	private final Matrix4f place = new Matrix4f();
	private int shown = -1;

	public CelestialWeatherModule() {
		super("celestial_weather", "Celestial Weather", Category.COSMETICS, "Statt Regen fallen Sternschnuppen, Meteore mit Einschlag, leuchtende Tropfen, Blüten oder Gold vom Himmel.");
		sounds.showIf(() -> kind.index() == 1);
	}

	/** True if the rain of the game must not be drawn. */
	public boolean replacesRain() {
		return isEnabled();
	}

	@Override
	protected void onDisable(Minecraft client) {
		stars.clear();
		splashes.clear();
	}

	/** Chance per tick and step of the amount. */
	private double rate() {
		return switch (kind.index()) {
			case 1 -> 0.018;
			case 2 -> 2.6;
			case 3, 7 -> 0.35;
			case 4, 5 -> 0.7;
			case 6 -> 0.4;
			default -> 0.67;
		};
	}

	@Override
	public void onTick(Minecraft client) {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		Vec3 center = client.player.position();
		boolean fresh = shown != kind.index();
		if (fresh) {
			// Nothing of the old kind may land as the new one.
			shown = kind.index();
			stars.clear();
			splashes.clear();
		}
		if (when.index() == 0 || client.level.getRainLevel(1) > 0.2F) {
			double much = rate() * amount.get();
			int count = (int) much + (random.nextDouble() < much % 1 ? 1 : 0);
			if (fresh && (kind.index() == 3 || kind.index() == 7)) {
				count = (int) (much * 130); // Slow things are in the air at once
			}
			for (int i = 0; i < count && stars.size() < 900; i++) {
				spawn(center, random);
			}
		}
		float now = AnimationManager.time();
		splashes.removeIf(splash -> now - splash.start > (kind.index() == 1 ? 2.2F : 0.6F));
		stars.removeIf(star -> {
			double sway = kind.index() == 3 || kind.index() == 7 ? 0.035 : 0;
			star.age++;
			star.place = star.place.add(star.speed).add(Math.sin(now * 1.6 + star.seed) * sway, 0, Math.cos(now * 1.3 + star.seed) * sway);
			double ground = client.level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(star.place.x), Mth.floor(star.place.z));
			if (star.place.y > ground && star.place.y > center.y - 30) {
				return false;
			}
			if (star.place.distanceTo(center) < range.get() + 6) {
				land(star, new Vec3(star.place.x, ground + 0.03, star.place.z), now);
			}
			return true;
		});
	}

	private void spawn(Vec3 center, ThreadLocalRandom random) {
		double wide = range.get();
		double x = center.x + random.nextDouble(-wide, wide);
		double z = center.z + random.nextDouble(-wide, wide);
		int main = color.argb();
		float seed = random.nextFloat() * 20;
		switch (kind.index()) {
			case 1 -> stars.add(new Star(new Vec3(x - 14, center.y + 30 + random.nextDouble(8), z - 8), new Vec3(0.62, -1.25, 0.36), 0xFFFF8A3D, 0.8F + random.nextFloat() * 0.7F, seed));
			case 2 -> stars.add(new Star(new Vec3(x, center.y + random.nextDouble(12, 20), z), new Vec3(0.03, -1.05, 0.02), Colors.mix(main, 0xFFFFFFFF, random.nextFloat() * 0.5F), 0.7F + random.nextFloat() * 0.5F, seed));
			case 3 -> stars.add(new Star(new Vec3(x, center.y + random.nextDouble(1, 13), z), new Vec3(0.03, -0.055, 0.02), Colors.mix(0xFFFFA8C8, 0xFFFFE3EE, random.nextFloat()), 0.8F + random.nextFloat() * 0.5F, seed));
			case 4 -> stars.add(new Star(new Vec3(x, center.y + random.nextDouble(12, 20), z), new Vec3(0, -0.42, 0), 0xFFFFD65A, 0.9F + random.nextFloat() * 0.4F, seed));
			case 5 -> stars.add(new Star(new Vec3(x, center.y + random.nextDouble(12, 20), z), new Vec3(0, -0.36, 0), Colors.mix(main, 0xFFFFFFFF, random.nextFloat() * 0.35F), 0.7F + random.nextFloat() * 0.7F, seed));
			case 6 -> stars.add(new Star(new Vec3(x, center.y + random.nextDouble(8, 16), z), new Vec3(0.01, -0.13, 0), Colors.mix(0xFFFF4D78, 0xFFFF8FB0, random.nextFloat()), 0.8F + random.nextFloat() * 0.6F, seed));
			case 7 -> stars.add(new Star(new Vec3(x, center.y + random.nextDouble(1, 13), z), new Vec3(0.02, -0.045, 0.01), Colors.mix(0xFFFFFFFF, main, random.nextFloat() * 0.35F), 0.9F + random.nextFloat() * 0.6F, seed));
			default -> {
				double speed = random.nextDouble(0.55, 0.95);
				stars.add(new Star(new Vec3(x, center.y + random.nextDouble(12, 24), z), new Vec3(0.35 * speed, -speed, 0.2 * speed), Colors.mix(main, 0xFFFFFFFF, random.nextFloat() * 0.6F), random.nextFloat() * 0.5F + 0.6F, seed));
			}
		}
	}

	private void land(Star star, Vec3 at, float now) {
		switch (kind.index()) {
			case 1 -> {
				splashes.add(new Splash(at, now, star.size * 2.4F, star.tint));
				new Particles.Kind(Shape.FLAME).size(0.34F * star.size, 0.5F).life(20).gravity(-0.004F).drag(0.84F).color(0xFFFFE08A, 0xFFFF3D1F).burst(at.x, at.y + 0.3, at.z, 22, 0.42);
				new Particles.Kind(Shape.SMOKE).size(0.45F * star.size, 0.4F).life(40).gravity(-0.005F).drag(0.86F).spin(0.04F).glow(0).color(0xA0484450, 0x30201E26).burst(at.x, at.y + 0.3, at.z, 12, 0.26);
				new Particles.Kind(Model3d.CUBE_SMALL).size(0.08F * star.size, 0.5F).life(44).gravity(0.030F).drag(0.95F).spin(0.5F).bounce(at.y, 0.4F).color(0xFF5A5564, 0xFF3A3644).fountain(at.x, at.y + 0.1, at.z, 12, 0.34);
				Vec3 you = Minecraft.getInstance().player.position();
				if (sounds.on() && at.distanceTo(you) < 26) {
					SoundFx.play("kills.boom", (float) (0.28 * (1 - at.distanceTo(you) / 30)), 0.7F);
				}
			}
			case 2 -> {
				if (splashes.size() < 200) {
					splashes.add(new Splash(at, now, 0.30F * star.size, star.tint));
				}
			}
			case 0 -> new Particles.Kind(Shape.SPARK).size(0.07F, 0.5F).life(18).gravity(0.02F).drag(0.92F).spin(0.2F).tail(2).bounce(at.y, 0.4F).color(0xFFFFFFFF, star.tint).burst(at.x, at.y + 0.1, at.z, 4, 0.09);
			case 4 -> Sparkle.COINS.kind(star.tint, 0.9F * star.size).life(26).bounce(at.y, 0.45F).add(at.x, at.y + 0.1, at.z, 0, 0.12, 0);
			case 5 -> new Particles.Kind(Model3d.CRYSTAL).size(0.05F, 0.5F).life(24).gravity(0.02F).drag(0.92F).spin(0.5F).bounce(at.y, 0.4F).color(star.tint, star.tint).burst(at.x, at.y + 0.1, at.z, 4, 0.11);
			default -> {
			}
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		float time = AnimationManager.time();
		for (Splash splash : splashes) {
			float age = time - splash.start;
			if (kind.index() == 1) {
				float wave = Math.min(1, age / 0.45F);
				float fade = Mth.clamp((2.2F - age) * 1.2F, 0, 1);
				canvas.ground(Shape.SHOCKWAVE, splash.place.x, splash.place.y + 0.03, splash.place.z, splash.size * 1.7F, 0, Colors.fade(0xFFFFD9A0, 1 - wave), 1, 0.1F + 0.85F * wave, 0, 2);
				canvas.ground(Shape.CRACKS, splash.place.x, splash.place.y + 0.02, splash.place.z, splash.size, splash.start, Colors.fade(splash.tint, fade), 0.9F, Math.min(1, age * 4), 0, splash.start);
				canvas.glow(splash.place.x, splash.place.y + 0.4, splash.place.z, splash.size * 1.6F, Colors.fade(0xFFFFC27A, Math.max(0, 1 - age * 2.4F)));
			} else {
				float wave = Math.min(1, age / 0.55F);
				canvas.ground(Shape.RING, splash.place.x, splash.place.y, splash.place.z, splash.size, 0, Colors.fade(splash.tint, (1 - wave) * 0.9F), 1, 0.1F + 0.8F * wave, 0.07F, 0);
			}
		}
		for (Star star : stars) {
			Vec3 at = star.place.add(star.speed.scale(partialTick));
			// Grows when it appears
			float born = Math.min(1, (star.age + partialTick) / 10);
			switch (kind.index()) {
				case 1 -> {
					Vec3 tail = at.subtract(star.speed.scale(7));
					canvas.ribbon(tail, at, 0.02F, 0.42F * star.size, Colors.fade(0xFFFF3D1F, 0), Colors.fade(star.tint, 0.55F), 1);
					canvas.ribbon(at.subtract(star.speed.scale(4)), at, 0.01F, 0.17F * star.size, Colors.fade(0xFFFFE08A, 0), 0xFFFFF3CF, 1);
					canvas.place(place, at.x, at.y, at.z).rotateXYZ(time * 3, time * 2 + star.seed, star.seed).scale(0.20F * star.size);
					canvas.draw(Model3d.CUBE, place, 0xFF6A5A58, time, 0.8F, false);
					canvas.glow(at.x, at.y, at.z, 0.95F * star.size, Colors.fade(star.tint, 0.8F));
				}
				case 2 -> {
					canvas.ribbon(at.subtract(star.speed.scale(1.3)), at, 0.004F, 0.034F * star.size, Colors.fade(star.tint, 0), Colors.fade(star.tint, 0.75F), 0.7F);
					canvas.ribbon(at.subtract(star.speed.scale(0.7)), at, 0.002F, 0.012F * star.size, Colors.fade(0xFFFFFFFF, 0), 0xFFFFFFFF, 0.7F);
				}
				case 3 -> {
					canvas.place(place, at.x, at.y, at.z).rotateXYZ(time * 1.3F + star.seed, time * 0.9F + star.seed * 2, time * 1.1F).scale(0.15F * star.size * born);
					canvas.draw(Model3d.PETAL_SMALL, place, star.tint, time, 0.95F, false);
				}
				case 4 -> {
					canvas.place(place, at.x, at.y, at.z).rotateXYZ(time * 3 + star.seed, time * 4 + star.seed, 0).scale(0.14F * star.size * born);
					canvas.draw(Model3d.COIN, place, star.tint, time, 1, false);
				}
				case 5 -> {
					canvas.place(place, at.x, at.y, at.z).rotateXYZ(time * 1.6F + star.seed, time * 2 + star.seed, 0.4F).scale(0.19F * star.size * born);
					canvas.draw(Model3d.CRYSTAL, place, star.tint, time, 1, false);
				}
				case 6 -> {
					canvas.faceCamera(canvas.place(place, at.x, at.y, at.z), at.x, at.z).rotateZ(0.3F * Mth.sin(time * 2 + star.seed)).scale(0.18F * star.size * born);
					canvas.draw(Model3d.HEART_SMALL, place, star.tint, time, 1, false);
				}
				case 7 -> canvas.billboard(Shape.FEATHER, at.x, at.y, at.z, 0.30F * star.size * born, 0.8F * Mth.sin(time * 1.3F + star.seed), star.tint, 0.3F, 0, 0, 0);
				default -> {
					canvas.ribbon(at.subtract(star.speed.scale(3.2)), at, 0.004F, 0.045F * star.size, Colors.fade(star.tint, 0), star.tint, 1);
					canvas.billboard(Shape.SPARK, at.x, at.y, at.z, 0.20F * star.size, time, 0xFFFFFFFF, 1, 0, 0, 0);
					canvas.glow(at.x, at.y, at.z, 0.30F * star.size, Colors.fade(star.tint, 0.6F));
				}
			}
		}
	}
}
