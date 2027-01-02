package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import de.novaclient.Modules;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.skin.Skin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
abstract class ScreenMixin {
	@Shadow
	public int width;
	@Shadow
	public int height;
	@Unique
	private final Anim nova$open = new Anim(0);

	/** Behind inventories: blurred instead of almost black. */
	@Inject(method = "renderTransparentBackground", at = @At("HEAD"), cancellable = true)
	private void nova$dim(GuiGraphics graphics, CallbackInfo info) {
		if (Skin.dim(graphics, width, height)) {
			info.cancel();
		}
	}

	/** Windows grow a little when they open. */
	@WrapMethod(method = "renderWithTooltipAndSubtitles")
	private void nova$pop(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, Operation<Void> original) {
		Object self = this;
		if (!(self instanceof AbstractContainerScreen<?>) && !(self instanceof PauseScreen) || !Modules.GUI_THEME.pop()) {
			original.call(graphics, mouseX, mouseY, partialTick);
			return;
		}
		float open = Anim.easeOut(nova$open.to(1, Anim.NORMAL));
		graphics.pose().pushMatrix();
		float scale = 0.93F + 0.07F * open;
		graphics.pose().translate(width / 2F, height / 2F);
		graphics.pose().scale(scale, scale);
		graphics.pose().translate(-width / 2F, -height / 2F);
		original.call(graphics, mouseX, mouseY, partialTick);
		graphics.pose().popMatrix();
	}
}
