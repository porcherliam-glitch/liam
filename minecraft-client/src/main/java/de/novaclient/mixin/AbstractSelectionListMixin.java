package de.novaclient.mixin;

import de.novaclient.ui.skin.Skin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.layouts.LayoutElement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSelectionList.class)
abstract class AbstractSelectionListMixin {
	@Inject(method = "renderSelection", at = @At("HEAD"), cancellable = true)
	private void nova$selection(GuiGraphics graphics, @Coerce LayoutElement entry, int color, CallbackInfo info) {
		if (Skin.selection(graphics, entry.getX(), entry.getY(), entry.getWidth(), entry.getHeight())) {
			info.cancel();
		}
	}
}
