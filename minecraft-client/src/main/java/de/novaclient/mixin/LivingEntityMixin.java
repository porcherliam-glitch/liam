package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.novaclient.Modules;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@ModifyReturnValue(method = "getCurrentSwingDuration", at = @At("RETURN"))
	private int nova$swingSpeed(int ticks) {
		return (Object) this instanceof LocalPlayer ? Modules.VIEW_MODEL.swingDuration(ticks) : ticks;
	}

	@ModifyReturnValue(method = "canStandOnFluid", at = @At("RETURN"))
	private boolean nova$walkOnWater(boolean stands, FluidState fluid) {
		return stands || (Object) this instanceof LocalPlayer player && Modules.JESUS.carries(player, fluid);
	}

	@ModifyReturnValue(method = "isPushable", at = @At("RETURN"))
	private boolean nova$standFirm(boolean pushable) {
		return pushable && !((Object) this instanceof LocalPlayer && Modules.ANTI_KNOCKBACK.ignoresPushing());
	}
}
