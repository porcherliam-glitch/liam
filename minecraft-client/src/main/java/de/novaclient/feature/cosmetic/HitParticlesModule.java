package de.novaclient.feature.cosmetic;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

public final class HitParticlesModule extends Module {
	private final ModeSetting type = mode("type", "Art", "Funken", "Herzen", "Flammen", "Seelen", "Noten");
	private final NumberSetting amount = number("amount", "Menge", 10, 2, 40, 2);

	public HitParticlesModule() {
		super("hit_particles", "HitFX", Category.COSMETICS, "Partikel bei jedem Treffer (nur für dich).");
	}

	public void onAttack(Minecraft client, Entity target) {
		if (!isEnabled()) {
			return;
		}
		SimpleParticleType particle = switch (type.get()) {
			case "Herzen" -> ParticleTypes.HEART;
			case "Flammen" -> ParticleTypes.FLAME;
			case "Seelen" -> ParticleTypes.SOUL_FIRE_FLAME;
			case "Noten" -> ParticleTypes.NOTE;
			default -> ParticleTypes.ELECTRIC_SPARK;
		};
		RandomSource random = client.level.getRandom();
		for (int i = 0; i < amount.asInt(); i++) {
			client.level.addParticle(particle, target.getRandomX(0.8), target.getRandomY(), target.getRandomZ(0.8),
					random.nextGaussian() * 0.05, random.nextDouble() * 0.08, random.nextGaussian() * 0.05);
		}
	}
}
