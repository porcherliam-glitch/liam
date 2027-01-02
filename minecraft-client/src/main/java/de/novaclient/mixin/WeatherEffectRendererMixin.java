package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.novaclient.Modules;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.world.level.biome.Biome;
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

	@ModifyReturnValue(method = "getPrecipitationAt", at = @At("RETURN"))
	private Biome.Precipitation nova$otherWeather(Biome.Precipitation original) {
		return Modules.WEATHER_CHANGER.snows() ? Biome.Precipitation.SNOW : Modules.WEATHER_CHANGER.rainsEverywhere() ? Biome.Precipitation.RAIN : original;
	}
}
