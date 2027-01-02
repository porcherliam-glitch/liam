package de.novaclient.mixin;

import java.util.List;

import de.novaclient.Modules;
import de.novaclient.ui.skin.PauseMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
abstract class PauseScreenMixin extends Screen {
	@Shadow
	@Final
	private boolean showPauseMenu;

	protected PauseScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void nova$arrange(CallbackInfo info) {
		if (showPauseMenu && Modules.GUI_THEME.pause()) {
			List<Button> own = PauseMenu.buttons(this);
			own.forEach(this::addRenderableWidget);
			PauseMenu.arrange(this, children(), own);
		}
	}

	@Inject(method = "renderBackground", at = @At("TAIL"))
	private void nova$backdrop(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo info) {
		if (showPauseMenu && Modules.GUI_THEME.pause()) {
			PauseMenu.backdrop(graphics);
		}
	}
}
