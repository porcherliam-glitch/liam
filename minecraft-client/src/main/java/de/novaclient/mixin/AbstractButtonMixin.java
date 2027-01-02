package de.novaclient.mixin;

import de.novaclient.ui.skin.ButtonIcons;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractButton.class)
abstract class AbstractButtonMixin {
	@Inject(method = "renderWidget", at = @At("TAIL"))
	private void nova$icon(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo info) {
		ButtonIcons.draw(graphics, (AbstractWidget) (Object) this);
	}
}
