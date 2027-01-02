package de.novaclient.mixin;

import de.novaclient.ui.skin.Skin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenMixin extends Screen {
	@Shadow
	protected int leftPos;
	@Shadow
	protected int topPos;
	@Shadow
	protected int imageWidth;
	@Shadow
	protected int imageHeight;
	@Shadow
	protected Slot hoveredSlot;
	protected AbstractContainerScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "renderBackground", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderBg(Lnet/minecraft/client/gui/GuiGraphics;FII)V"))
	private void nova$plate(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo info) {
		Skin.plate(graphics, (AbstractContainerScreen<?>) (Object) this, leftPos, topPos, imageWidth, imageHeight);
	}

	@Inject(method = "renderBackground", at = @At("TAIL"))
	private void nova$slots(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo info) {
		Skin.slots(graphics, (AbstractContainerScreen<?>) (Object) this, leftPos, topPos);
	}

	@Inject(method = "renderTooltip", at = @At("HEAD"))
	private void nova$rarity(GuiGraphics graphics, int mouseX, int mouseY, CallbackInfo info) {
		if (hoveredSlot != null && hoveredSlot.hasItem()) {
			Skin.rarity(hoveredSlot.getItem());
		}
	}
}
