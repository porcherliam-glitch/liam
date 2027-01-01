package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.novaclient.Modules;
import de.novaclient.feature.world.XRayModule;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	@Shadow
	protected int missTime;

	@ModifyReturnValue(method = "shouldEntityAppearGlowing", at = @At("RETURN"))
	private boolean nova$glow(boolean glowing, Entity entity) {
		return glowing || Modules.ESP.shows(entity) || Modules.ITEM_ESP.isEnabled() && entity instanceof ItemEntity item && Modules.ITEM_ESP.shows(item);
	}

	@Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
	private void nova$silentAim(CallbackInfoReturnable<Boolean> info) {
		if (missTime <= 0 && Modules.SILENT_AIM.onClick((Minecraft) (Object) this)) {
			info.setReturnValue(true);
		}
	}

	// Smooth lighting would darken ores that sit inside stone.
	@ModifyReturnValue(method = "useAmbientOcclusion", at = @At("RETURN"))
	private static boolean nova$xrayLight(boolean enabled) {
		return enabled && !XRayModule.active;
	}
}
