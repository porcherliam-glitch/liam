package de.novaclient.feature.cosmetic;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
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
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class KillEffectModule extends Module implements WorldEffect {
	private static final int KINDS = 13;

	private static final class Kill {
		private final Vec3 place;
		private final float height;
		private final int type;
		private final long seed = System.nanoTime();
		private final int life;
		private int age;

		private Kill(Vec3 place, float height, int type) {
			this.place = place;
			this.height = height;
			this.type = type;
			life = switch (type) {
				case 5, 6, 12 -> 46;
				case 7, 8, 9 -> 54;
				case 10 -> 48;
				case 11 -> 62;
				default -> 34;
			};
		}
	}

	private final ModeSetting type = mode("type", "Effekt", "Blitz", "Seele", "Explosion", "Sternenregen", "Magiekreis", "Schwarzes Loch", "Eiskristalle", "Phönix", "Schmetterlinge",
			"Kirschblüten-Wirbel", "Totenschädel", "Feuerwerk", "Himmelsstrahl", "Jedes Mal ein anderer");
	private final NumberSetting size = number("size", "Größe (%)", 100, 50, 200, 10);
	private final NumberSetting amount = number("amount", "Menge der Teilchen (%)", 100, 20, 300, 10);
	private final BoolSetting ground = bool("ground", "Druckwelle am Boden", true);
	private final ThemedColor color = themedColor();
	private final Matrix4f model = new Matrix4f();
	private final List<Kill> kills = new ArrayList<>();

	public KillEffectModule() {
		super("kill_effect", "KillFX", Category.COSMETICS, "13 Effekte, wenn du jemanden besiegst: Blitz, Schwarzes Loch, Phönix, Feuerwerk, Eiskristalle und mehr.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		kills.clear();
	}

	private int count(int normal) {
		return Math.max(1, Math.round(normal * amount.asFloat() / 100));
	}

	public void onKill(LivingEntity target) {
		if (!isEnabled()) {
			return;
		}
		Vec3 feet = target.position();
		int kind = type.index() == KINDS ? ThreadLocalRandom.current().nextInt(KINDS) : type.index();
		kills.add(new Kill(feet, target.getBbHeight(), kind));
		float scale = size.asFloat() / 100;
		int main = color.argb();
		int light = Colors.mix(main, 0xFFFFFFFF, 0.6F);
		double middle = feet.y + target.getBbHeight() / 2;
		double floor = Particles.ground(feet.x, feet.y + 0.5, feet.z);
		switch (kind) {
			case 0 -> new Particles.Kind(Shape.SPARK).size(0.2F * scale, 0.5F).life(28).gravity(0.02F).spin(0.2F).tail(3).bounce(floor, 0.45F).color(0xFFFFFFFF, main)
					.burst(feet.x, feet.y + 0.3, feet.z, count(44), 0.5 * scale);
			case 1 -> {
				new Particles.Kind(Shape.GLOW).size(0.09F * scale, 0.5F).life(40).gravity(-0.003F).drag(0.9F).tail(2).color(light, main).burst(feet.x, middle, feet.z, count(30), 0.14);
				new Particles.Kind(Model3d.GHOST_SMALL).size(0.11F * scale, 0.4F).life(44).gravity(-0.004F).drag(0.9F).sway(0.02F).color(main, main).burst(feet.x, middle, feet.z, count(8), 0.16);
			}
			case 2 -> {
				new Particles.Kind(Shape.GLOW).size(0.70F * scale, 0.4F).life(13).drag(0.78F).color(0xFFFFE9B0, 0xFFFF4A1C).burst(feet.x, middle, feet.z, count(16), 0.46 * scale);
				new Particles.Kind(Shape.FLAME).size(0.34F * scale, 0.4F).life(22).gravity(-0.006F).drag(0.82F).color(0xFFFFD070, 0xFFFF3A14).burst(feet.x, middle, feet.z, count(26), 0.55 * scale);
				new Particles.Kind(Shape.SMOKE).size(0.55F * scale, 0.4F).life(38).gravity(-0.004F).drag(0.82F).spin(0.04F).glow(0)
						.color(0xB0484450, 0x40201E26).burst(feet.x, middle, feet.z, count(20), 0.42 * scale);
				new Particles.Kind(Model3d.CRYSTAL).size(0.10F * scale, 0.5F).life(44).gravity(0.035F).spin(0.6F).tail(3).bounce(floor, 0.45F).color(main, main)
						.burst(feet.x, middle, feet.z, count(28), 0.7 * scale);
			}
			case 3 -> new Particles.Kind(Model3d.STAR_SMALL).size(0.14F * scale, 0.5F).life(54).gravity(0.028F).drag(0.97F).spin(0.3F).tail(3).bounce(floor, 0.55F)
					.color(0xFFFFD65A, 0xFFFFB13D).burst(feet.x, feet.y + target.getBbHeight() + 1.6, feet.z, count(46), 0.34 * scale);
			case 6 -> new Particles.Kind(Model3d.SNOWFLAKE_SMALL).size(0.13F * scale, 0.5F).life(44).gravity(0.004F).drag(0.88F).spin(0.15F).sway(0.012F).color(light, light)
					.burst(feet.x, middle, feet.z, count(22), 0.24 * scale);
			case 7 -> new Particles.Kind(Shape.FLAME).size(0.26F * scale, 0.5F).life(24).gravity(-0.012F).drag(0.86F).color(0xFFFFE08A, 0xFFFF3D1F).burst(feet.x, feet.y + 0.4, feet.z, count(34), 0.34 * scale);
			case 8 -> new Particles.Kind(Shape.BUTTERFLY).size(0.24F * scale, 0.45F).life(56).gravity(-0.0035F).drag(0.93F).sway(0.030F).glow(0.45F).color(Colors.mix(main, 0xFFFFFFFF, 0.25F), main)
					.burst(feet.x, middle, feet.z, count(28), 0.20 * scale);
			case 10 -> new Particles.Kind(Shape.SMOKE).size(0.45F * scale, 0.4F).life(40).gravity(-0.006F).drag(0.86F).spin(0.04F).glow(0.1F).color(Colors.fade(main, 0.55F), 0x30100818)
					.burst(feet.x, middle, feet.z, count(22), 0.22 * scale);
			case 12 -> new Particles.Kind(Shape.SPARK).size(0.16F * scale, 0.5F).life(34).gravity(0.016F).drag(0.92F).tail(3).color(0xFFFFFFFF, main)
					.fountain(feet.x, feet.y + 0.1, feet.z, count(46), 0.46 * scale);
			case 4 -> new Particles.Kind(Shape.SPARK).size(0.13F * scale, 0.4F).life(40).gravity(-0.005F).drag(0.93F).twinkle(0.6F).color(light, main)
					.burst(feet.x, feet.y + 0.2, feet.z, count(36), 0.22 * scale);
			default -> {
			}
		}
	}

	@Override
	public void onTick(Minecraft client) {
		kills.removeIf(kill -> ++kill.age >= kill.life);
		int main = color.argb();
		int light = Colors.mix(main, 0xFFFFFFFF, 0.6F);
		float scale = size.asFloat() / 100;
		ThreadLocalRandom random = ThreadLocalRandom.current();
		for (Kill kill : kills) {
			double x = kill.place.x;
			double y = kill.place.y;
			double z = kill.place.z;
			switch (kill.type) {
				case 5 -> swallow(kill, main, light, scale, random);
				case 7 -> {
					if (kill.age < 40) {
						new Particles.Kind(Shape.FLAME).size(0.20F * scale, 0.4F).life(18).gravity(0.004F).drag(0.9F).color(0xFFFFC04D, 0xFFFF3D1F)
								.burst(x, y + rise(kill.age), z, count(3), 0.06);
					}
				}
				case 9 -> {
					if (kill.age < 34) {
						Particles.Kind petal = Sparkle.PETALS.kind(main, 1.15F * scale).sway(0.006F).drag(0.95F);
						for (int i = 0; i < count(4); i++) {
							double angle = kill.age * 0.55 + i * Math.PI / 2;
							double far = (0.5 + kill.age * 0.035) * scale;
							petal.add(x + Math.cos(angle) * far, y + 0.1 + kill.age * 0.045, z + Math.sin(angle) * far, -Math.sin(angle) * 0.11, 0.055, Math.cos(angle) * 0.11);
						}
					}
				}
				case 11 -> fireworks(kill, scale, random);
				default -> {
				}
			}
		}
	}

	/** Everything around is pulled in, then it bursts. */
	private void swallow(Kill kill, int main, int light, float scale, ThreadLocalRandom random) {
		double y = kill.place.y + 1.2;
		if (kill.age < 26) {
			Particles.Kind kind = new Particles.Kind(Shape.SPARK).size(0.12F * scale, 0.5F).life(9).drag(1.06F).tail(3).color(light, main);
			for (int i = 0; i < count(6); i++) {
				double angle = random.nextDouble() * Math.PI * 2;
				double far = (2.0 + random.nextDouble() * 1.4) * scale;
				double dx = Math.cos(angle) * far;
				double dz = Math.sin(angle) * far;
				double dy = random.nextGaussian() * 0.5 * scale;
				// A little sideways, so that it swirls
				kind.add(kill.place.x + dx, y + dy, kill.place.z + dz, -dx * 0.085 - dz * 0.06, -dy * 0.09, -dz * 0.085 + dx * 0.06);
			}
		} else if (kill.age == 30) {
			new Particles.Kind(Shape.SPARK).size(0.22F * scale, 0.5F).life(24).drag(0.88F).tail(3).color(0xFFFFFFFF, main).burst(kill.place.x, y, kill.place.z, count(70), 0.85 * scale);
			new Particles.Kind(Shape.SHOCKWAVE).size(3.2F * scale, 0).life(12).color(light, main).add(kill.place.x, y, kill.place.z, 0, 0, 0);
		}
	}

	private void fireworks(Kill kill, float scale, ThreadLocalRandom random) {
		for (int rocket = 0; rocket < 3; rocket++) {
			int start = rocket * 9;
			int flight = kill.age - start;
			double x = kill.place.x + (rocket - 1) * 1.6 * scale;
			double z = kill.place.z + (rocket == 1 ? 0.9 : -0.4) * scale;
			double top = kill.place.y + (3.6 + (rocket == 1 ? 1.1 : 0)) * scale;
			if (flight > 0 && flight < 11) {
				double y = kill.place.y + (top - kill.place.y) * (1 - Math.pow(1 - flight / 11.0, 2));
				new Particles.Kind(Shape.SPARK).size(0.10F * scale, 0.5F).life(12).gravity(0.004F).color(0xFFFFF3C0, 0xFFFF9A3D).burst(x, y, z, 3, 0.03);
			} else if (flight == 11) {
				int first = Colors.fromHsv(random.nextFloat(), 0.70F, 1, 1);
				int second = rocket == 1 ? color.argb() : Colors.fromHsv(random.nextFloat(), 0.70F, 1, 1);
				new Particles.Kind(Shape.SPARK).size(0.19F * scale, 0.4F).life(32).gravity(0.008F).drag(0.91F).tail(4).twinkle(0.5F).color(0xFFFFFFFF, first).burst(x, top, z, count(44), 0.42 * scale);
				new Particles.Kind(Shape.GLOW).size(0.11F * scale, 0.4F).life(36).gravity(0.010F).drag(0.90F).tail(3).color(second, second).burst(x, top, z, count(26), 0.26 * scale);
				new Particles.Kind(Shape.GLOW).size(1.9F * scale, 0).life(6).color(0xFFFFFFFF, first).add(x, top, z, 0, 0, 0);
				SoundFx.play("hit.bell", 0.25F, 0.7F + random.nextFloat() * 0.3F);
			}
		}
	}

	private static double rise(float age) {
		float t = Math.min(1, age / 46);
		return 0.6 + 3.6 * t * t * (3 - 2 * t);
	}

	/** For the test. */
	public int shown() {
		return kills.size();
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		float scale = size.asFloat() / 100;
		int main = color.argb();
		int light = Colors.mix(main, 0xFFFFFFFF, 0.6F);
		for (Kill kill : kills) {
			float age = kill.age + partialTick;
			float progress = age / kill.life;
			double x = kill.place.x;
			double y = kill.place.y;
			double z = kill.place.z;
			float wave = Mth.clamp(age / 14, 0, 1);
			float fadeOut = Mth.clamp((1 - progress) * 2.5F, 0, 1);
			if (ground.on() && kill.type != 5 && kill.type != 4) {
				canvas.ground(Shape.SHOCKWAVE, x, y + 0.06, z, 4.4F * scale, 0, Colors.fade(light, 1 - wave), 1, 0.12F + 0.85F * wave, 0, 1);
			}
			switch (kill.type) {
				case 0 -> drawBolt(canvas, kill, age, main, light);
				case 1 -> {
					float fade = Mth.clamp(age / 5, 0, 1) * Mth.clamp((1 - progress) * 2, 0, 1);
					canvas.beam(x, y, z, 0.55F * scale, 5 * scale, Colors.fade(main, 0.55F * fade), age * 0.05F);
					double ghostX = x + Math.sin(age * 0.22) * 0.12;
					double ghostY = y + 0.7 + progress * 2.8;
					canvas.faceCamera(canvas.place(model, ghostX, ghostY, z), ghostX, z).rotateZ(0.12F * Mth.sin(age * 0.2F)).scale(0.5F * scale * fade);
					canvas.draw(Model3d.GHOST, model, main, age * 0.05F, 1, false);
				}
				case 2 -> canvas.glow(x, y + kill.height / 2, z, 3.2F * scale, Colors.fade(0xFFFFB05A, Math.max(0, 1 - age / 7)));
				case 3 -> canvas.ground(Shape.STAR, x, y + 0.07, z, 2.0F * scale * wave, age * 0.05F, Colors.fade(main, 0.38F * fadeOut), 1, 0, 0, 0);
				case 11 -> canvas.ground(Shape.GLOW, x, y + 0.05, z, 2.6F * scale, 0, Colors.fade(main, 0.35F * fadeOut), 1, 0.1F, 0, 0);
				case 5 -> drawHole(canvas, kill, age, scale, main, light);
				case 6 -> drawIce(canvas, kill, age, scale, main, light);
				case 7 -> drawPhoenix(canvas, kill, age, scale);
				case 8 -> {
					canvas.beam(x, y, z, 0.8F * scale, 4 * scale, Colors.fade(main, 0.30F * fadeOut), age * 0.04F);
					canvas.ground(Shape.GLOW, x, y + 0.05, z, 1.8F * scale, 0, Colors.fade(main, 0.6F * fadeOut), 1, 0.2F, 0, 0);
				}
				case 9 -> {
					canvas.ground(Shape.RING, x, y + 0.06, z, 2.2F * scale, 0, Colors.fade(0xFFFFA8C8, 0.8F * fadeOut), 1, 0.55F + 0.1F * Mth.sin(age * 0.2F), 0.05F, 0);
					canvas.beam(x, y, z, 1.0F * scale, 3.4F * scale, Colors.fade(0xFFFFA8C8, 0.22F * fadeOut), age * 0.05F);
				}
				case 10 -> {
					float grow = Anim.easeOut(Math.min(1, age / 9));
					double top = y + 1.3 + progress * 1.5;
					float shake = age < 9 ? 0 : Mth.sin(age * 0.9F) * 0.05F;
					canvas.billboard(Shape.GLOW, x, top, z, 1.9F * scale * grow, 0, Colors.fade(main, 0.45F * fadeOut), 1, 0, 0, 0);
					canvas.billboard(Shape.SKULL, x, top, z, 1.25F * scale * grow, shake, Colors.fade(main, 0.55F * fadeOut), 1, 0, 0, 0);
					canvas.billboard(Shape.SKULL, x, top, z, 1.12F * scale * grow, shake, Colors.fade(0xFFF6F2FF, fadeOut), 0.25F, 0, 0, 0);
				}
				case 12 -> {
					float thin = age < 6 ? age / 6 : Math.max(0, 1 - (age - 6) / 34);
					canvas.beam(x, y, z, 1.1F * scale * thin, 60, Colors.fade(main, 0.8F * thin), age * 0.10F);
					canvas.beam(x, y, z, 0.35F * scale * thin, 60, Colors.fade(0xFFFFFFFF, thin), age * 0.16F);
					for (int i = 0; i < 4; i++) {
						float fall = (age * 0.055F + i / 4F) % 1;
						canvas.ground(Shape.RING, x, y + 9 * (1 - fall) * scale, z, 1.5F * scale, 0, Colors.fade(light, thin * Mth.sin(fall * Mth.PI)), 1, 0.9F, 0.04F, 0);
					}
					canvas.ground(Shape.CRACKS, x, y + 0.05, z, 3.0F * scale, 0.4F, Colors.fade(main, fadeOut), 0.8F, wave, 0, kill.seed % 100 / 10F);
				}
				case 4 -> {
					float open = Mth.clamp(age / 8, 0, 1);
					canvas.ground(Shape.RUNE, x, y + 0.06, z, 1.9F * scale * (1 - (1 - open) * (1 - open)), 0, Colors.fade(main, fadeOut), 1, 0, 0, age * 0.06F);
					canvas.ground(Shape.RUNE, x, y + 1.1, z, 1.1F * scale * open, 0, Colors.fade(light, 0.7F * fadeOut), 1, 0, 0, -age * 0.08F);
					canvas.beam(x, y, z, 0.9F * scale, 3.5F * scale * open, Colors.fade(main, 0.35F * fadeOut), age * 0.05F);
				}
				default -> {
				}
			}
		}
	}

	private void drawHole(WorldCanvas canvas, Kill kill, float age, float scale, int main, int light) {
		double y = kill.place.y + 1.2;
		float open = age < 26 ? Anim.easeOut(Math.min(1, age / 12)) : Math.max(0, 1 - (age - 26) / 4);
		if (open <= 0) {
			float burst = Mth.clamp((age - 30) / 8, 0, 1);
			canvas.glow(kill.place.x, y, kill.place.z, 3.4F * scale, Colors.fade(light, 1 - burst));
			canvas.ground(Shape.SHOCKWAVE, kill.place.x, kill.place.y + 0.06, kill.place.z, 6 * scale, 0, Colors.fade(light, 1 - burst), 1, 0.1F + 0.88F * burst, 0, 3);
			return;
		}
		float big = 0.62F * scale * open * (1 + 0.04F * Mth.sin(age * 1.7F));
		for (int i = 0; i < 3; i++) {
			// Thin disks of light that turn around the hole, each tilted differently
			canvas.place(model, kill.place.x, y, kill.place.z).rotateY(age * (0.09F + 0.03F * i)).rotateX(0.35F + 0.30F * i).rotateY(age * 0.2F).scale(big * (1.55F + 0.28F * i));
			canvas.draw(Model3d.PLANET_RING, model, Colors.mix(main, 0xFFFFC27A, 0.25F * i), age * 0.05F, 1, true);
		}
		canvas.billboard(Shape.GLOW, kill.place.x, y, kill.place.z, big * 2.5F, 0, Colors.fade(main, 0.8F * open), 1, 0.3F, 0, 0);
		canvas.billboard(Shape.DISC, kill.place.x, y, kill.place.z, big, 0, 0xFF020106, 0, 0.06F, 0, 0);
		canvas.billboard(Shape.RING, kill.place.x, y, kill.place.z, big * 1.2F, 0, light, 1, 0.84F, 0.06F, 0);
		float pull = age * 0.06F % 1;
		canvas.ground(Shape.RING, kill.place.x, kill.place.y + 0.06, kill.place.z, 3.2F * scale, 0, Colors.fade(main, 0.7F * open * pull), 1, 0.95F - 0.85F * pull, 0.04F, 0);
	}

	private void drawIce(WorldCanvas canvas, Kill kill, float age, float scale, int main, int light) {
		Random random = new Random(kill.seed);
		float gone = Mth.clamp((age - 34) / 10, 0, 1);
		for (int i = 0; i < 13; i++) {
			float late = i == 0 ? 0 : 1 + random.nextFloat() * 4;
			float grow = Anim.easeOut(Mth.clamp((age - late) / 6, 0, 1)) * (1 - gone);
			float angle = i * 2.4F + random.nextFloat() * 0.5F;
			float far = i == 0 ? 0 : (0.45F + random.nextFloat() * 0.85F) * scale;
			float high = (i == 0 ? 1.25F : 0.35F + random.nextFloat() * 0.55F) * scale * grow;
			if (high <= 0.01F) {
				continue;
			}
			canvas.place(model, kill.place.x + Mth.cos(angle) * far, kill.place.y + high * 0.72, kill.place.z + Mth.sin(angle) * far).rotateY(-angle).rotateZ(i == 0 ? 0.05F : -0.42F)
					.rotateY(random.nextFloat() * 6).scale(high * 0.55F, high, high * 0.55F);
			canvas.draw(Model3d.CRYSTAL, model, Colors.mix(main, 0xFFBFF2FF, 0.55F), age * 0.05F, 1, false);
		}
		canvas.ground(Shape.HEX, kill.place.x, kill.place.y + 0.06, kill.place.z, 2.4F * scale * Math.min(1, age / 8), 0.3F, Colors.fade(light, 1 - gone), 1, 0.86F, 0.04F, 0);
		canvas.ground(Shape.CRACKS, kill.place.x, kill.place.y + 0.05, kill.place.z, 2.4F * scale, 0, Colors.fade(0xFF9FE8FF, 1 - gone), 0.7F, Math.min(1, age / 10), 0, 2);
	}

	private void drawPhoenix(WorldCanvas canvas, Kill kill, float age, float scale) {
		float fade = Mth.clamp(age / 6, 0, 1) * Mth.clamp((kill.life - age) / 10, 0, 1);
		double y = kill.place.y + rise(age);
		float beat = Mth.sin(age * 0.42F);
		float yaw = canvas.yawTo(kill.place.x, kill.place.z);
		for (int side = -1; side <= 1; side += 2) {
			canvas.place(model, kill.place.x, y, kill.place.z).rotateY(yaw).translate(side * 0.10F * scale, 0.1F, 0).rotateY(side * (0.35F + 0.45F * beat)).rotateZ(side * (0.18F + 0.28F * beat)).scale(1.15F * scale * fade);
			canvas.draw(side < 0 ? Model3d.FEATHER_WING_RIGHT : Model3d.FEATHER_WING, model, 0xFFFF7A1E, age * 0.06F, 1, true);
		}
		canvas.place(model, kill.place.x, y + 0.1, kill.place.z).rotateY(yaw).scale(0.42F * scale * fade);
		canvas.draw(Model3d.FIRE, model, 0xFFFF8A2A, age * 0.08F, 1, false);
		canvas.glow(kill.place.x, y + 0.2, kill.place.z, 2.6F * scale, Colors.fade(0xFFFF8A2A, 0.55F * fade));
		canvas.beam(kill.place.x, kill.place.y, kill.place.z, 0.6F * scale, (float) (y - kill.place.y), Colors.fade(0xFFFF8A2A, 0.5F * fade), age * 0.08F);
	}

	private static void drawBolt(WorldCanvas canvas, Kill kill, float age, int main, int light) {
		// Three short flashes, each with another shape.
		int flash = (int) (age / 4);
		if (flash > 2) {
			return;
		}
		float fade = 1 - age % 4 / 4 * 0.8F;
		Random random = new Random(kill.seed + flash);
		Vec3 from = kill.place;
		for (int i = 0; i < 18; i++) {
			Vec3 to = from.add((random.nextDouble() - 0.5) * 1.5, 1.1 + random.nextDouble() * 0.7, (random.nextDouble() - 0.5) * 1.5);
			canvas.ribbon(from, to, 0.55F, 0.55F, Colors.fade(main, 0.35F * fade), Colors.fade(main, 0.35F * fade), 1);
			canvas.ribbon(from, to, 0.13F, 0.13F, Colors.fade(light, fade), Colors.fade(light, fade), 1);
			if (random.nextInt(4) == 0) {
				Vec3 branch = to;
				for (int k = 0; k < 4; k++) {
					Vec3 next = branch.add((random.nextDouble() - 0.5) * 1.8, -0.2 - random.nextDouble() * 0.9, (random.nextDouble() - 0.5) * 1.8);
					canvas.ribbon(branch, next, 0.07F - k * 0.014F, 0.056F - k * 0.014F, Colors.fade(light, fade * 0.8F), Colors.fade(light, fade * 0.6F), 1);
					branch = next;
				}
			}
			from = to;
		}
		canvas.glow(kill.place.x, kill.place.y + 0.5, kill.place.z, 3.5F, Colors.fade(light, 0.7F * fade));
	}
}
