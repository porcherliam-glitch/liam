package de.liamclient.mixin;

import de.liamclient.Modules;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class GuiMixin {
	@Inject(method = "renderTextureOverlay", at = @At("HEAD"), cancellable = true)
	private void liamclient$noPumpkin(GuiGraphics graphics, Identifier texture, float opacity, CallbackInfo info) {
		if (Modules.REMOVALS.pumpkin() && texture.getPath().contains("pumpkin")) {
			info.cancel();
		}
	}
}
