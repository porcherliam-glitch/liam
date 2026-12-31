package de.liamclient.combat;

import de.liamclient.setting.NumberSetting;
import net.minecraft.world.entity.Entity;

public final class HitBoxesModule extends TargetingModule {
	private final NumberSetting size = number("size", "Vergrößerung", 0.3, 0.1, 1.0, 0.1);

	public HitBoxesModule() {
		super("hit_boxes", "HitBoxes", "Macht die Trefferfläche von Gegnern größer.");
	}

	/** Extra margin around the hitbox used for aiming, read by the entity mixin. */
	public float extraFor(Entity entity) {
		return isEnabled() && isTarget(entity) ? size.asFloat() : 0;
	}
}
