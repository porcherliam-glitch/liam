package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.novaclient.Modules;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
abstract class EntityMixin {
	@ModifyReturnValue(method = "getPickRadius", at = @At("RETURN"))
	private float nova$hitBoxes(float radius) {
		Entity self = (Entity) (Object) this;
		return self.level().isClientSide() ? radius + Modules.HIT_BOXES.extraFor(self) : radius;
	}

	// The outline of the glowing effect uses the team color.
	@ModifyReturnValue(method = "getTeamColor", at = @At("RETURN"))
	private int nova$espColor(int color) {
		Entity self = (Entity) (Object) this;
		if (!self.level().isClientSide()) {
			return color;
		}
		if (self instanceof ItemEntity item && Modules.ITEM_ESP.isEnabled()) {
			return Modules.ITEM_ESP.color(item);
		}
		return Modules.ESP.shows(self) ? Modules.ESP.color(self) : color;
	}
}
