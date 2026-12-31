package de.liamclient.mixin;

import de.liamclient.LiamClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(method = "onButton", at = @At("HEAD"))
	private void liamclient$countClick(long window, MouseButtonInfo button, int action, CallbackInfo info) {
		if (action == 1 && minecraft.screen == null && window == minecraft.getWindow().handle()) {
			LiamClient.cps().onMousePress(button.button());
		}
	}

	// Slower mouse while zoomed, so aiming stays easy.
	@ModifyArg(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), index = 0)
	private double liamclient$zoomTurnX(double value) {
		return value * LiamClient.zoom().factor(1.0F);
	}

	@ModifyArg(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), index = 1)
	private double liamclient$zoomTurnY(double value) {
		return value * LiamClient.zoom().factor(1.0F);
	}
}
