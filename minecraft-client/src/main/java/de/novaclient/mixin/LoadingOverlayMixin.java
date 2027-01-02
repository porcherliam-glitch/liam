package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import de.novaclient.Modules;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The first thing you see: dark instead of red, with a bar in your own colors. Only plain rectangles, because nothing else is loaded yet. */
@Mixin(LoadingOverlay.class)
abstract class LoadingOverlayMixin {
	@Shadow
	private float currentProgress;

	@ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Ljava/util/function/IntSupplier;getAsInt()I"))
	private int nova$dark(int color) {
		return Modules.GUI_THEME.loading() ? 0xFF090A10 : color;
	}

	@Inject(method = "drawProgressBar", at = @At("HEAD"), cancellable = true)
	private void nova$bar(GuiGraphics graphics, int left, int top, int right, int bottom, float visible, CallbackInfo info) {
		if (!Modules.GUI_THEME.loading()) {
			return;
		}
		info.cancel();
		int y = (top + bottom) / 2;
		int width = right - left;
		int filled = Math.round(width * currentProgress);
		graphics.fill(left + 1, y - 2, right - 1, y + 2, Colors.fade(0x26FFFFFF, visible));
		graphics.fill(left, y - 1, right, y + 1, Colors.fade(0x26FFFFFF, visible));
		float time = System.nanoTime() / 1.0E9F % 1000;
		for (int i = 0; i < filled; i++) {
			float share = i / (float) Math.max(1, width);
			// A light runs along the bar from time to time
			float light = Math.max(0, 1 - Math.abs(share - time * 0.6F % 1.4F) * 9);
			int color = Colors.mix(Colors.mix(ThemeManager.primary(), ThemeManager.secondary(), share), 0xFFFFFFFF, 0.55F * light);
			int half = i == 0 || i == filled - 1 ? 1 : 2;
			graphics.fill(left + i, y - half - 4, left + i + 1, y + half + 4, Colors.fade(color, 0.07F * visible));
			graphics.fill(left + i, y - half - 2, left + i + 1, y + half + 2, Colors.fade(color, 0.13F * visible));
			graphics.fill(left + i, y - half, left + i + 1, y + half, Colors.fade(color, visible));
		}
	}
}
