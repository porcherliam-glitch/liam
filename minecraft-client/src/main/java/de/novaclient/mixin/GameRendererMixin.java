package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import de.novaclient.Modules;
import de.novaclient.fx.Fx;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
	@Inject(method = "render", at = @At("HEAD"))
	private void nova$startFrame(DeltaTracker tracker, boolean renderLevel, CallbackInfo info) {
		AnimationManager.nextFrame();
		ThemeManager.update();
	}

	@Inject(method = "renderItemInHand", at = @At("TAIL"))
	private void nova$handGlow(float partialTick, boolean sleeping, Matrix4f view, CallbackInfo info) {
		Fx.drawHand();
	}

	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;doEntityOutline()V", shift = At.Shift.AFTER))
	private void nova$screenEffects(DeltaTracker tracker, boolean renderLevel, CallbackInfo info) {
		Fx.drawScreen();
	}

	@Inject(method = "render", at = @At("TAIL"))
	private void nova$endFrame(DeltaTracker tracker, boolean renderLevel, CallbackInfo info) {
		Fx.endFrame();
	}

	@ModifyReturnValue(method = "getFov", at = @At("RETURN"))
	private float nova$zoom(float fov, @Local(argsOnly = true) float partialTick, @Local(argsOnly = true) boolean worldView) {
		// The second use of getFov draws the hand, which must not be zoomed.
		return worldView ? fov * Modules.ZOOM.factor(partialTick) : fov;
	}

	@Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
	private void nova$noHurtShake(PoseStack pose, float partialTick, CallbackInfo info) {
		if (Modules.REMOVALS.hurtShake()) {
			info.cancel();
		}
	}
}
