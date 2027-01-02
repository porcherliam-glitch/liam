package de.novaclient.mixin;

import java.util.function.Predicate;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.novaclient.Modules;
import de.novaclient.util.Rotations;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
abstract class LocalPlayerMixin {
	@ModifyReturnValue(method = "itemUseSpeedMultiplier", at = @At("RETURN"))
	private float nova$noSlow(float multiplier) {
		return Modules.NO_SLOW.multiplier(multiplier);
	}

	@ModifyReturnValue(method = "isSlowDueToUsingItem", at = @At("RETURN"))
	private boolean nova$keepSprint(boolean slow) {
		return slow && !Modules.NO_SLOW.allowsSprint();
	}

	@ModifyExpressionValue(method = "modifyInput", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
	private double nova$fastSneak(double speed) {
		return Modules.NO_SLOW.sneaking(speed);
	}

	@ModifyExpressionValue(method = {"raycastHitResult", "pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;"},
			at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/EntitySelector;CAN_BE_PICKED:Ljava/util/function/Predicate;"))
	private static Predicate<Entity> nova$lookThrough(Predicate<Entity> original) {
		return Modules.IGNORE_ENTITY.isEnabled() ? original.and(entity -> !Modules.IGNORE_ENTITY.ignores(entity)) : original;
	}

	@ModifyReturnValue(method = "raycastHitResult", at = @At("RETURN"))
	private HitResult nova$hitThroughWebs(HitResult found, float partialTick) {
		return Modules.WEB_HIT.change((LocalPlayer) (Object) this, found, partialTick);
	}

	@Inject(method = "swing", at = @At("HEAD"))
	private void nova$swing(InteractionHand hand, CallbackInfo info) {
		if (hand == InteractionHand.MAIN_HAND) {
			Modules.SLOW_SWING.onSwing(Minecraft.getInstance());
		}
	}

	// Modules may look somewhere else for the server only.
	@ModifyExpressionValue(method = "sendPosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getYRot()F"))
	private float nova$sentYaw(float yaw) {
		return Rotations.isActive() ? Rotations.yaw() : yaw;
	}

	@ModifyExpressionValue(method = "sendPosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getXRot()F"))
	private float nova$sentPitch(float pitch) {
		return Rotations.isActive() ? Rotations.pitch() : pitch;
	}

	@Inject(method = "sendPosition", at = @At("TAIL"))
	private void nova$sent(CallbackInfo info) {
		Rotations.sent();
	}
}
