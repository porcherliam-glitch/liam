package de.novaclient.feature.cosmetic;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Body;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class HitParticlesModule extends Module {
	private final ModeSetting type = mode("type", "Art", "Funken", "Herzen", "Flammen", "Seelen", "Sterne", "Kristalle", "Schneeflocken", "Blasen", "Würfel",
			"Welle");
	private final NumberSetting amount = number("amount", "Menge", 18, 2, 80, 2);
	private final NumberSetting size = number("size", "Größe (%)", 100, 40, 250, 10);
	private final ThemedColor color = themedColor();

	public HitParticlesModule() {
		super("hit_particles", "HitFX", Category.COSMETICS, "Herzen, Sterne, Kristalle und mehr bei jedem Treffer.");
	}

	public void onHit(LivingEntity target, boolean critical) {
		if (!isEnabled()) {
			return;
		}
		Vec3 middle = target.getBoundingBox().getCenter().add(0, target.getBbHeight() * 0.12, 0);
		int main = color.argb();
		int light = Colors.mix(main, 0xFFFFFFFF, 0.55F);
		float scale = size.asFloat() / 100 * (critical ? 1.3F : 1);
		int count = amount.asInt() * (critical ? 3 : 2) / 2;
		Particles.Kind kind = switch (type.get()) {
			case "Herzen" -> new Particles.Kind(Model3d.HEART_SMALL).life(28).gravity(-0.002F).drag(0.84F).color(0xFFFF4D78, 0xFFFF6F98);
			case "Flammen" -> new Particles.Kind(Shape.GLOW).life(18).gravity(-0.008F).drag(0.84F).color(0xFFFFC04D, 0xFFFF3D1F);
			case "Seelen" -> new Particles.Kind(Model3d.GHOST_SMALL).life(34).gravity(-0.004F).drag(0.82F).color(main, main);
			case "Sterne" -> new Particles.Kind(Model3d.STAR_SMALL).life(30).gravity(0.012F).spin(0.35F).color(0xFFFFD65A, 0xFFFFB13D);
			case "Kristalle" -> new Particles.Kind(Model3d.CRYSTAL).life(30).gravity(0.022F).spin(0.5F).color(main, main);
			case "Schneeflocken" -> new Particles.Kind(Model3d.SNOWFLAKE_SMALL).life(38).gravity(0.004F).drag(0.86F).spin(0.15F).color(light, light);
			case "Blasen" -> new Particles.Kind(Model3d.BUBBLE_SMALL).life(36).gravity(-0.004F).drag(0.85F).color(main, light);
			case "Würfel" -> new Particles.Kind(Model3d.CUBE_SMALL).life(28).gravity(0.018F).spin(0.5F).color(main, light);
			default -> new Particles.Kind(Shape.SPARK).life(20).gravity(0.008F).spin(0.2F).color(light, main);
		};
		kind.light(Math.max(0.6F, Body.light(Minecraft.getInstance(), middle)));
		if (type.is("Welle")) {
			new Particles.Kind(Shape.SHOCKWAVE).size(1.2F * scale, 0).life(9).color(light, main).add(middle.x, middle.y, middle.z, 0, 0, 0);
		}
		kind.size(baseSize() * scale, 0.45F);
		kind.burst(middle.x, middle.y, middle.z, count, critical ? 0.34 : 0.24);
		// A short flash in the middle.
		new Particles.Kind(Shape.GLOW).size(0.5F * scale, 0.1F).life(5).color(light, main).add(middle.x, middle.y, middle.z, 0, 0, 0);
		if (critical) {
			ThreadLocalRandom random = ThreadLocalRandom.current();
			new Particles.Kind(Shape.SHOCKWAVE).size(0.9F * scale, 0).life(8).color(light, main)
					.add(middle.x, middle.y + random.nextDouble() * 0.1, middle.z, 0, 0, 0);
		}
	}

	private float baseSize() {
		return switch (type.get()) {
			case "Flammen" -> 0.15F;
			case "Funken", "Welle" -> 0.17F;
			case "Seelen", "Schneeflocken" -> 0.13F;
			case "Würfel" -> 0.065F;
			default -> 0.10F;
		};
	}
}
