package de.novaclient.mixin;

import de.novaclient.Modules;
import de.novaclient.fx.Fx;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
abstract class SkyRendererMixin {
	// The first thing drawn into every sky; all other parts are left out if our own sky is there.
	@Inject(method = {"renderSkyDisc", "renderEndSky"}, at = @At("HEAD"), cancellable = true)
	private void nova$ownSky(CallbackInfo info) {
		if (Fx.drawSky()) {
			info.cancel();
		}
	}

	@Inject(method = {"renderSunriseAndSunset", "renderSunMoonAndStars", "renderDarkDisc", "renderEndFlash"}, at = @At("HEAD"), cancellable = true)
	private void nova$nothingElse(CallbackInfo info) {
		if (Modules.SKY.isEnabled()) {
			info.cancel();
		}
	}
}
