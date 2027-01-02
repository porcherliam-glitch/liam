package de.novaclient.mixin;

import de.novaclient.ui.skin.AdvancementPlate;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AdvancementsScreen.class)
abstract class AdvancementsScreenMixin {
	@Inject(method = "renderInside", at = @At("HEAD"))
	private void nova$plate(GuiGraphics graphics, int left, int top, CallbackInfo info) {
		AdvancementPlate.draw(graphics, left, top);
	}
}
