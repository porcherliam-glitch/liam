package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import de.novaclient.Modules;
import de.novaclient.ui.skin.TitleMenu;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
abstract class TitleScreenMixin extends Screen {
	protected TitleScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void nova$arrange(CallbackInfo info) {
		if (Modules.GUI_THEME.title()) {
			addRenderableWidget(TitleMenu.clientButton(this));
			addRenderableWidget(TitleMenu.figure(this));
			TitleMenu.arrange(this, children());
		}
	}

	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"))
	private void nova$backdrop(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo info) {
		if (Modules.GUI_THEME.title()) {
			TitleMenu.backdrop(graphics, width, height, mouseX, mouseY);
		}
	}

	@WrapWithCondition(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/LogoRenderer;renderLogo(Lnet/minecraft/client/gui/GuiGraphics;IF)V"))
	private boolean nova$logo(LogoRenderer logo, GuiGraphics graphics, int width, float alpha) {
		return !Modules.GUI_THEME.title();
	}

	@WrapWithCondition(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/SplashRenderer;render(Lnet/minecraft/client/gui/GuiGraphics;ILnet/minecraft/client/gui/Font;F)V"))
	private boolean nova$splash(SplashRenderer splash, GuiGraphics graphics, int width, Font font, float alpha) {
		return !Modules.GUI_THEME.title();
	}
}
