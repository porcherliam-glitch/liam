package de.liamclient.mixin;

import de.liamclient.LiamClient;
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

	// Only while playing: never while typing in the chat or a menu.
	@Inject(method = "keyPress", at = @At("HEAD"))
	private void liamclient$moduleKeys(long window, int action, KeyEvent event, CallbackInfo info) {
		if (action == 1 && minecraft.screen == null && minecraft.player != null && window == minecraft.getWindow().handle()) {
			LiamClient.onKeyPressed(event.key());
		}
	}
}
