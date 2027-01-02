package de.novaclient.mixin;

import de.novaclient.Modules;
import de.novaclient.ui.skin.DeathMenu;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DeathScreen.class)
abstract class DeathScreenMixin extends Screen {
	@Shadow
	@Final
	private Component causeOfDeath;
	@Shadow
	@Final
	private boolean hardcore;
	@Shadow
	@Final
	private LocalPlayer player;

	protected DeathScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void nova$arrange(CallbackInfo info) {
		if (Modules.GUI_THEME.death()) {
			addRenderableWidget(DeathMenu.arrange(this, children(), player));
		}
	}

	@Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
	private void nova$backdrop(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo info) {
		if (Modules.GUI_THEME.death()) {
			DeathMenu.backdrop(graphics, this, causeOfDeath, hardcore, player);
			info.cancel();
		}
	}

	@Inject(method = "visitText", at = @At("HEAD"), cancellable = true)
	private void nova$ownText(ActiveTextCollector texts, CallbackInfo info) {
		if (Modules.GUI_THEME.death()) {
			info.cancel();
		}
	}
}
