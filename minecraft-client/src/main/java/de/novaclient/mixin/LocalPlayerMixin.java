package de.novaclient.mixin;

import java.util.function.Predicate;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.novaclient.Modules;
import de.novaclient.util.Rotations;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
abstract class LocalPlayerMixin {
	@ModifyReturnValue(method = "itemUseSpeedMultiplier", at = @At("RETURN"))
	private float nova$noSlow(float multiplier) {
		return Modules.NO_SLOW.isEnabled() ? 1.0F : multiplier;
	}

	@ModifyReturnValue(method = "isSlowDueToUsingItem", at = @At("RETURN"))
	private boolean nova$keepSprint(boolean slow) {
		return slow && !Modules.NO_SLOW.isEnabled();
	}

	@ModifyExpressionValue(method = {"raycastHitResult", "pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;"},
			at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/EntitySelector;CAN_BE_PICKED:Ljava/util/function/Predicate;"))
	private static Predicate<Entity> nova$lookThrough(Predicate<Entity> original) {
		return Modules.IGNORE_ENTITY.isEnabled() ? original.and(entity -> !Modules.IGNORE_ENTITY.ignores(entity)) : original;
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
