package de.novaclient.feature.cosmetic;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import de.novaclient.fx.Model3d;
import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class KillEffectModule extends Module implements WorldEffect {
	private static final int LIFETIME = 34;

	private static final class Kill {
		private final Vec3 place;
		private final float height;
		private final int type;
		private final long seed = System.nanoTime();
		private int age;

		private Kill(Vec3 place, float height, int type) {
			this.place = place;
			this.height = height;
			this.type = type;
		}
	}

	private final ModeSetting type = mode("type", "Effekt", "Blitz", "Seele", "Explosion", "Sternenregen", "Magiekreis");
	private final NumberSetting size = number("size", "Größe (%)", 100, 50, 200, 10);
	private final ThemedColor color = themedColor();
	private final Matrix4f ghost = new Matrix4f();
	private final List<Kill> kills = new ArrayList<>();

	public KillEffectModule() {
		super("kill_effect", "Kill Effect", Category.COSMETICS, "Blitz, Seele oder Explosion, wenn du jemanden besiegst.");
	}

	@Override
	protected void onDisable(Minecraft client) {
		kills.clear();
	}

	public void onKill(LivingEntity target) {
		if (!isEnabled()) {
			return;
		}
		Vec3 feet = target.position();
		kills.add(new Kill(feet, target.getBbHeight(), type.index()));
		float scale = size.asFloat() / 100;
		int main = color.argb();
		int light = Colors.mix(main, 0xFFFFFFFF, 0.6F);
		double middle = feet.y + target.getBbHeight() / 2;
		switch (type.index()) {
			case 0 -> new Particles.Kind(Shape.SPARK).size(0.2F * scale, 0.5F).life(24).gravity(0.02F).spin(0.2F).color(0xFFFFFFFF, main)
					.burst(feet.x, feet.y + 0.3, feet.z, 40, 0.5 * scale);
			case 1 -> new Particles.Kind(Shape.GLOW).size(0.09F * scale, 0.5F).life(40).gravity(-0.003F).drag(0.9F).color(light, main)
					.burst(feet.x, middle, feet.z, 30, 0.14);
			case 2 -> {
				new Particles.Kind(Shape.GLOW).size(0.5F * scale, 0.4F).life(16).drag(0.8F).color(0xFFFFF0C0, 0xFFFF4A1C)
						.burst(feet.x, middle, feet.z, 24, 0.5 * scale);
				new Particles.Kind(Shape.SMOKE).size(0.55F * scale, 0.4F).life(38).gravity(-0.004F).drag(0.82F).spin(0.04F).glow(0)
						.color(0xB0484450, 0x40201E26).burst(feet.x, middle, feet.z, 20, 0.42 * scale);
				new Particles.Kind(Model3d.CRYSTAL).size(0.10F * scale, 0.5F).life(34).gravity(0.035F).spin(0.6F).color(main, main)
						.burst(feet.x, middle, feet.z, 26, 0.7 * scale);
			}
			case 3 -> new Particles.Kind(Model3d.STAR_SMALL).size(0.14F * scale, 0.5F).life(44).gravity(0.028F).drag(0.97F).spin(0.3F)
					.color(0xFFFFD65A, 0xFFFFB13D).burst(feet.x, feet.y + target.getBbHeight() + 1.6, feet.z, 46, 0.34 * scale);
			default -> new Particles.Kind(Shape.SPARK).size(0.13F * scale, 0.4F).life(40).gravity(-0.005F).drag(0.93F).color(light, main)
					.burst(feet.x, feet.y + 0.2, feet.z, 36, 0.22 * scale);
		}
	}

	@Override
	public void onTick(Minecraft client) {
		kills.removeIf(kill -> ++kill.age >= LIFETIME);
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
			float progress = age / LIFETIME;
			double x = kill.place.x;
			double y = kill.place.y;
			double z = kill.place.z;
			float wave = Mth.clamp(age / 14, 0, 1);
			switch (kill.type) {
				case 0 -> {
					drawBolt(canvas, kill, age, main, light);
					canvas.ground(Shape.SHOCKWAVE, x, y + 0.06, z, 4 * scale, 0, Colors.fade(light, 1 - wave), 1, 0.15F + 0.8F * wave, 0, 1);
				}
				case 1 -> {
					float fade = Mth.clamp(age / 5, 0, 1) * Mth.clamp((1 - progress) * 2, 0, 1);
					canvas.beam(x, y, z, 0.55F * scale, 5 * scale, Colors.fade(main, 0.55F * fade), age * 0.05F);
					double ghostX = x + Math.sin(age * 0.22) * 0.12;
					double ghostY = y + 0.7 + progress * 2.8;
					canvas.faceCamera(canvas.place(ghost, ghostX, ghostY, z), ghostX, z).rotateZ(0.12F * Mth.sin(age * 0.2F)).scale(0.5F * scale * fade);
					canvas.draw(Model3d.GHOST, ghost, main, age * 0.05F, 1, false);
				}
				case 2 -> {
					canvas.ground(Shape.SHOCKWAVE, x, y + 0.06, z, 5 * scale, 0, Colors.fade(light, 1 - wave), 1, 0.1F + 0.85F * wave, 0, 2);
					canvas.glow(x, y + kill.height / 2, z, 3.2F * scale, Colors.fade(0xFFFFB05A, Math.max(0, 1 - age / 7)));
				}
				case 3 -> canvas.ground(Shape.RING, x, y + 0.06, z, 2.2F * scale, 0, Colors.fade(main, 1 - wave), 1, 0.2F + 0.65F * wave, 0.05F, 0);
				default -> {
					float open = Mth.clamp(age / 8, 0, 1);
					float fade = Mth.clamp((1 - progress) * 2.5F, 0, 1);
					canvas.ground(Shape.RUNE, x, y + 0.06, z, 1.9F * scale * (1 - (1 - open) * (1 - open)), 0, Colors.fade(main, fade), 1, 0, 0, age * 0.06F);
					canvas.beam(x, y, z, 0.9F * scale, 3.5F * scale * open, Colors.fade(main, 0.35F * fade), age * 0.05F);
				}
			}
		}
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
