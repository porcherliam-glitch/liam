package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;

/** Less smoke and light from explosions, so that you keep seeing your opponent. The particle and sound mixins ask this module. */
public final class NoExplosionsModule extends Module {
	private final ModeSetting what = mode("what", "Was verschwindet", "Alle Explosions-Wolken", "Nur die großen Wolken", "Wolken, Rauch und Splitter");
	private final NumberSetting volume = number("volume", "Lautstärke der Explosionen (%)", 60, 0, 100, 5);
	private final BoolSetting totem = bool("totem", "Auch die Funken vom Totem", false);

	public NoExplosionsModule() {
		super("no_explosions", "No Explosions", Category.RENDER, "Keine Explosions-Wolken und leiserer Knall, bessere Sicht im Kristallkampf.");
	}

	public boolean hides(ParticleType<?> type) {
		if (!isEnabled()) {
			return false;
		}
		boolean big = type == ParticleTypes.EXPLOSION_EMITTER;
		boolean small = type == ParticleTypes.EXPLOSION;
		boolean smoke = type == ParticleTypes.POOF || type == ParticleTypes.LARGE_SMOKE || type == ParticleTypes.SMOKE;
		return big || small && what.index() != 1 || smoke && what.index() == 2 || totem.on() && type == ParticleTypes.TOTEM_OF_UNDYING;
	}

	/** Share of the normal loudness. */
	public float loudness(String sound) {
		return isEnabled() && sound.contains("explode") ? volume.asFloat() / 100 : 1;
	}
}
