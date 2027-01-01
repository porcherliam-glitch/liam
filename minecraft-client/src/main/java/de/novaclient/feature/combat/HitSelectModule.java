package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Holds back hits that would do nothing because the opponent was just hit. */
public final class HitSelectModule extends Module {
	private final NumberSetting ticks = number("ticks", "Erlaubt ab Rest-Unverwundbarkeit (Ticks)", 1, 0, 8, 1);

	public HitSelectModule() {
		super("hit_select", "Hit Select", Category.COMBAT, "Lässt nur Schläge durch, die auch Schaden machen.");
	}

	public boolean blocks(Entity target) {
		return isEnabled() && target instanceof LivingEntity living && living.hurtTime > ticks.asInt();
	}
}
