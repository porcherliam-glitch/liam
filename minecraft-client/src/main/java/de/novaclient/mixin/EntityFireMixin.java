package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.novaclient.Modules;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
abstract class EntityFireMixin {
	@ModifyReturnValue(method = "displayFireAnimation", at = @At("RETURN"))
	private boolean nova$noFlames(boolean burns) {
		return burns && !Modules.NO_FLAME.isGone((Entity) (Object) this);
	}
}
