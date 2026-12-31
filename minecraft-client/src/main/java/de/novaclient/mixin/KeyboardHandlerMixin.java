package de.novaclient.mixin;

import de.novaclient.NovaClient;
import de.novaclient.ui.input.KeyState;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
abstract class KeyboardHandlerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(method = "keyPress", at = @At("HEAD"))
	private void nova$moduleKeys(long window, int action, KeyEvent event, CallbackInfo info) {
		if (window != minecraft.getWindow().handle()) {
			return;
		}
		KeyState.set(event.key(), action != 0);
		// Only while playing: never while typing in the chat or a menu.
		if (action == 1 && minecraft.screen == null && minecraft.player != null) {
			NovaClient.onKeyPressed(event.key());
		}
	}
}
