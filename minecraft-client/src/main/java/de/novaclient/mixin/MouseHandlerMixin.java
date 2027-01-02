package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.novaclient.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(method = "onButton", at = @At("HEAD"))
	private void nova$mouseButtons(long window, MouseButtonInfo button, int action, CallbackInfo info) {
		if (action == 1 && minecraft.screen == null && window == minecraft.getWindow().handle()) {
			Modules.CPS.onMousePress(button.button());
			Modules.CLICK_PULSE.onPress(button.button());
			if (button.button() == 2) {
				Modules.FRIENDS.onMiddleClick(minecraft);
				Modules.CLICK_ACTION.onMiddleClick(minecraft);
			}
		}
	}

	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void nova$zoomWheel(long window, double x, double y, CallbackInfo info) {
		if (minecraft.screen == null && window == minecraft.getWindow().handle() && (Modules.ZOOM.onScroll(y) || Modules.FREECAM.onScroll(y) || Modules.FREELOOK.onScroll(y))) {
			info.cancel();
		}
	}

	// Freelook turns only the camera; zooming makes the mouse slower, so aiming stays easy.
	@WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
	private void nova$turn(LocalPlayer player, double x, double y, Operation<Void> original) {
		float zoom = Modules.ZOOM.mouseFactor();
		if (Modules.AUTO_MINE.holdsView()) {
			return;
		}
		if (Modules.FREELOOK.looking()) {
			Modules.FREELOOK.turn(x * zoom, y * zoom);
		} else {
			double[] soft = Modules.SMOOTH_CAMERA.soften(minecraft, x * zoom, y * zoom);
			original.call(player, soft[0], soft[1]);
		}
	}
}
