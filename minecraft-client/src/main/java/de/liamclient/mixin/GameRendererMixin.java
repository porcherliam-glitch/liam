package de.liamclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import de.liamclient.LiamClient;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
	@ModifyReturnValue(method = "getFov", at = @At("RETURN"))
	private float liamclient$zoom(float fov, @Local(argsOnly = true) float partialTick, @Local(argsOnly = true) boolean worldView) {
		// The second use of getFov draws the hand, which must not be zoomed.
		return worldView ? fov * LiamClient.zoom().factor(partialTick) : fov;
	}
}
