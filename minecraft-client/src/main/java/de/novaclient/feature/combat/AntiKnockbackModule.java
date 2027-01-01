package de.novaclient.feature.combat;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Takes less or no knockback. The packet mixin asks this module. */
public final class AntiKnockbackModule extends Module {
	private final NumberSetting horizontal = number("horizontal", "Seitlich (%)", 0, 0, 100, 5);
	private final NumberSetting vertical = number("vertical", "Nach oben (%)", 0, 0, 100, 5);
	private final NumberSetting chance = number("chance", "Wie oft (%)", 100, 10, 100, 5);

	public AntiKnockbackModule() {
		super("anti_knockback", "AntiKnockback", Category.COMBAT, "Treffer und Explosionen stoßen dich nicht mehr weg.");
	}

	/** @param before movement of the player before the hit */
	public Vec3 change(Vec3 knockback, Vec3 before) {
		if (!isEnabled() || ThreadLocalRandom.current().nextInt(100) >= chance.asInt()) {
			return knockback;
		}
		double sideways = horizontal.get() / 100;
		double upwards = vertical.get() / 100;
		return new Vec3(Mth.lerp(sideways, before.x, knockback.x), Mth.lerp(upwards, before.y, knockback.y), Mth.lerp(sideways, before.z, knockback.z));
	}
}
