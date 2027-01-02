package de.novaclient.feature.cosmetic;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Body;
import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.fx.Sparkle;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class HitParticlesModule extends Module {
	private final ModeSetting type = mode("type", "Art", "Funken", "Herzen", "Flammen", "Seelen", "Sterne", "Kristalle", "Schneeflocken", "Blasen", "Würfel",
			"Welle", "Kirschblüten", "Schmetterlinge", "Blitze", "Musiknoten", "Totenköpfe", "Federn", "Blätter", "Münzen", "Monde", "Regenbogen", "Jedes Mal etwas anderes");
	private final ModeSetting flight = mode("flight", "Wie sie fliegen", "In alle Richtungen", "Weg von dir", "Fontäne nach oben", "Ring um den Gegner", "Spirale");
	private final NumberSetting amount = number("amount", "Menge", 18, 2, 80, 2);
	private final NumberSetting size = number("size", "Größe (%)", 100, 40, 250, 10);
	private final NumberSetting speed = number("speed", "Tempo (%)", 100, 20, 300, 10);
	private final BoolSetting bounce = bool("bounce", "Hüpfen auf dem Boden", true);
	private final BoolSetting tails = bool("tails", "Lichtschweif hinter jedem Teil", true);
	private final BoolSetting flash = bool("flash", "Lichtblitz in der Mitte", true);
	private final ThemedColor color = themedColor();

	public HitParticlesModule() {
		super("hit_particles", "HitFX", Category.COSMETICS, "Bei jedem Treffer: Herzen, Sterne, Kirschblüten, Schmetterlinge, Totenköpfe und mehr, mit Lichtschweif.");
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
		double fast = (critical ? 0.34 : 0.24) * speed.get() / 100;
		Sparkle sparkle = type.index() == type.options().size() - 1 ? Sparkle.random() : Sparkle.of(type.get());
		if (type.is("Welle")) {
			new Particles.Kind(Shape.SHOCKWAVE).size(1.2F * scale, 0).life(9).color(light, main).add(middle.x, middle.y, middle.z, 0, 0, 0);
		}
		if (sparkle == null) {
			sparkle = Sparkle.SPARKS;
		}
		float around = Math.max(0.6F, Body.light(Minecraft.getInstance(), middle));
		double ground = bounce.on() && sparkle.isHeavy() ? Particles.ground(middle.x, middle.y, middle.z) : 0;
		// Colors that change by chance need a few kinds.
		int parts = sparkle == Sparkle.RAINBOW || sparkle == Sparkle.NOTES ? 6 : 1;
		for (int part = 0; part < parts; part++) {
			Particles.Kind kind = sparkle.kind(main, scale).light(around);
			if (bounce.on() && sparkle.isHeavy()) {
				kind.bounce(ground, 0.45F);
			}
			if (tails.on() && sparkle != Sparkle.BUBBLES) {
				kind.tail(sparkle.isHeavy() ? 2.6F : 1.6F);
			}
			fly(kind, target, middle, Math.max(1, count / parts), fast);
		}
		if (flash.on()) {
			new Particles.Kind(Shape.GLOW).size(0.55F * scale, 0.1F).life(5).color(light, main).add(middle.x, middle.y, middle.z, 0, 0, 0);
		}
		if (critical) {
			ThreadLocalRandom random = ThreadLocalRandom.current();
			new Particles.Kind(Shape.SHOCKWAVE).size(0.9F * scale, 0).life(8).color(light, main)
					.add(middle.x, middle.y + random.nextDouble() * 0.1, middle.z, 0, 0, 0);
		}
	}

	private void fly(Particles.Kind kind, LivingEntity target, Vec3 middle, int count, double fast) {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		switch (flight.index()) {
			case 1 -> {
				Vec3 way = Minecraft.getInstance().player.getLookAngle();
				for (int i = 0; i < count; i++) {
					double strength = fast * (0.5 + random.nextDouble());
					kind.add(middle.x, middle.y, middle.z, way.x * strength + random.nextGaussian() * fast * 0.35, way.y * strength + 0.06 + random.nextGaussian() * fast * 0.30,
							way.z * strength + random.nextGaussian() * fast * 0.35);
				}
			}
			case 2 -> kind.fountain(middle.x, middle.y, middle.z, count, fast * 1.15);
			case 3 -> kind.ring(middle.x, middle.y, middle.z, count, target.getBbWidth() * 0.4, fast * 0.8, 0.02);
			case 4 -> {
				double start = random.nextDouble() * Math.PI * 2;
				for (int i = 0; i < count; i++) {
					double share = (double) i / count;
					double angle = start + share * Math.PI * 4;
					kind.add(middle.x + Math.cos(angle) * 0.25, target.getY() + target.getBbHeight() * share, middle.z + Math.sin(angle) * 0.25, Math.cos(angle + 0.9) * fast * 0.8,
							0.05 + fast * 0.2, Math.sin(angle + 0.9) * fast * 0.8);
				}
			}
			default -> kind.burst(middle.x, middle.y, middle.z, count, fast);
		}
	}
}
