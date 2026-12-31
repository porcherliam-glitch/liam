package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import de.novaclient.Modules;
import de.novaclient.feature.render.FullbrightModule;
import de.novaclient.feature.world.XRayModule;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LightTexture.class)
abstract class LightTextureMixin {
	// The second floatValue() in this method is the brightness (gamma) setting.
	@ModifyExpressionValue(method = "updateLightTexture",
			at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 1))
	private float nova$fullbright(float gamma) {
		return Modules.FULLBRIGHT.isEnabled() || XRayModule.active ? FullbrightModule.BRIGHTNESS : gamma;
	}
}
