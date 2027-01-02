package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import de.novaclient.Modules;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DeltaTracker.Timer.class)
abstract class DeltaTrackerTimerMixin {
	@ModifyExpressionValue(method = "advanceGameTime", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/floats/FloatUnaryOperator;apply(F)F"))
	private float nova$timer(float millisPerTick) {
		return millisPerTick / (Modules.TIMER.factor() * Modules.TICK_SHIFT.factor());
	}
}
