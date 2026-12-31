package de.liamclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.liamclient.Modules;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
abstract class EntityMixin {
	@ModifyReturnValue(method = "getPickRadius", at = @At("RETURN"))
	private float liamclient$hitBoxes(float radius) {
		Entity self = (Entity) (Object) this;
		return self.level().isClientSide() ? radius + Modules.HIT_BOXES.extraFor(self) : radius;
	}

	// The outline of the glowing effect uses the team color.
	@ModifyReturnValue(method = "getTeamColor", at = @At("RETURN"))
	private int liamclient$espColor(int color) {
		Entity self = (Entity) (Object) this;
		return self.level().isClientSide() && Modules.ESP.shows(self) ? Modules.ESP.color(self) : color;
	}
}
