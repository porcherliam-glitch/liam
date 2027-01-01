package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import de.novaclient.Modules;
import de.novaclient.util.Miner;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
abstract class MultiPlayerGameModeMixin {
	@Inject(method = "stopDestroyBlock", at = @At("HEAD"), cancellable = true)
	private void nova$keepDigging(CallbackInfo info) {
		if (Miner.isDigging()) {
			info.cancel();
		}
	}

	// The third reading of the progress decides whether the block is finished. The server accepts 70 %.
	@ModifyExpressionValue(method = "continueDestroyBlock",
			at = @At(value = "FIELD", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;destroyProgress:F", opcode = Opcodes.GETFIELD, ordinal = 2))
	private float nova$speedMine(float progress) {
		return progress / Modules.SPEED_MINE.share();
	}
}
