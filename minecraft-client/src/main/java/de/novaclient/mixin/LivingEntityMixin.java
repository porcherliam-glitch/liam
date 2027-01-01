package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.novaclient.Modules;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@ModifyReturnValue(method = "getCurrentSwingDuration", at = @At("RETURN"))
	private int nova$swingSpeed(int ticks) {
		return (Object) this instanceof LocalPlayer ? Modules.VIEW_MODEL.swingDuration(ticks) : ticks;
	}
}
