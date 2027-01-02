package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.novaclient.Modules;
import de.novaclient.fx.Fx;
import de.novaclient.fx.HeldItems;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Aim;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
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
		if (renderLevel) {
			Modules.ZOOM.frame(AnimationManager.delta());
			Aim.frame(Minecraft.getInstance(), tracker.getGameTimeDeltaPartialTick(true), AnimationManager.delta());
		}
		ThemeManager.update();
	}

	@Inject(method = "renderItemInHand", at = @At("HEAD"))
	private void nova$beginHand(float partialTick, boolean sleeping, Matrix4f view, CallbackInfo info) {
		HeldItems.beginHand();
	}

	@Inject(method = "renderItemInHand", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderHandsWithItems(FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/player/LocalPlayer;I)V"))
	private void nova$heldItems(float partialTick, boolean sleeping, Matrix4f view, CallbackInfo info) {
		Fx.drawHeldItems();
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
		if (!worldView) {
			return Modules.CUSTOM_FOV.hand(fov);
		}
		return Modules.CUSTOM_FOV.world(fov, Minecraft.getInstance().options.fov().get()) * Modules.ZOOM.factor() * Modules.BASS_BOOSTER.zoom();
	}

	@ModifyReturnValue(method = "getProjectionMatrix", at = @At("RETURN"))
	private Matrix4f nova$stretch(Matrix4f projection) {
		float factor = Modules.STRETCHED_RES.factor();
		return factor == 1 ? projection : projection.scaleLocal(factor, 1, 1);
	}

	@Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
	private void nova$noHurtShake(PoseStack pose, float partialTick, CallbackInfo info) {
		if (Modules.REMOVALS.hurtShake()) {
			info.cancel();
		}
	}

	/** The view leans with slow, heavy hits. */
	@Inject(method = "bobHurt", at = @At("HEAD"))
	private void nova$leanWithHit(PoseStack pose, float partialTick, CallbackInfo info) {
		float lean = Modules.SLOW_SWING.lean();
		if (lean != 0) {
			pose.mulPose(Axis.ZP.rotationDegrees(lean));
		}
	}
}
