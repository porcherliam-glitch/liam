package de.liamclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.liamclient.Modules;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LocalPlayer.class)
abstract class LocalPlayerMixin {
	@ModifyReturnValue(method = "itemUseSpeedMultiplier", at = @At("RETURN"))
	private float liamclient$noSlow(float multiplier) {
		return Modules.NO_SLOW.isEnabled() ? 1.0F : multiplier;
	}

	@ModifyReturnValue(method = "isSlowDueToUsingItem", at = @At("RETURN"))
	private boolean liamclient$keepSprint(boolean slow) {
		return slow && !Modules.NO_SLOW.isEnabled();
	}
}
