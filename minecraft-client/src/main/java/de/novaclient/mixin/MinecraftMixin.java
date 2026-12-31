package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.novaclient.Modules;
import de.novaclient.feature.world.XRayModule;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	@ModifyReturnValue(method = "shouldEntityAppearGlowing", at = @At("RETURN"))
	private boolean nova$glow(boolean glowing, Entity entity) {
		return glowing || Modules.ESP.shows(entity) || Modules.ITEM_ESP.isEnabled() && entity instanceof ItemEntity;
	}

	// Smooth lighting would darken ores that sit inside stone.
	@ModifyReturnValue(method = "useAmbientOcclusion", at = @At("RETURN"))
	private static boolean nova$xrayLight(boolean enabled) {
		return enabled && !XRayModule.active;
	}
}
