package de.novaclient.mixin;

import de.novaclient.fx.SkyPainter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.PanoramaRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PanoramaRenderer.class)
abstract class PanoramaRendererMixin {
	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void nova$ownBackground(GuiGraphics graphics, int width, int height, boolean spin, CallbackInfo info) {
		if (SkyPainter.drawTitleScreen()) {
			info.cancel();
		}
	}
}
