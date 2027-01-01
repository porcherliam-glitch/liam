package de.novaclient.mixin;

import de.novaclient.Modules;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WeatherEffectRenderer.class)
abstract class WeatherEffectRendererMixin {
	@Inject(method = {"extractRenderState", "tickRainParticles"}, at = @At("HEAD"), cancellable = true)
	private void nova$noRain(CallbackInfo info) {
		if (Modules.CELESTIAL_WEATHER.replacesRain()) {
			info.cancel();
		}
	}
}
