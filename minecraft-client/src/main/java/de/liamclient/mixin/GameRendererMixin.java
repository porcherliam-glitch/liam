package de.liamclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import de.liamclient.Modules;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
	@ModifyReturnValue(method = "getFov", at = @At("RETURN"))
	private float liamclient$zoom(float fov, @Local(argsOnly = true) float partialTick, @Local(argsOnly = true) boolean worldView) {
		// The second use of getFov draws the hand, which must not be zoomed.
		return worldView ? fov * Modules.ZOOM.factor(partialTick) : fov;
	}

	@Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
	private void liamclient$noHurtShake(PoseStack pose, float partialTick, CallbackInfo info) {
		if (Modules.REMOVALS.hurtShake()) {
			info.cancel();
		}
	}
}
