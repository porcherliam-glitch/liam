package de.novaclient.mixin;

import de.novaclient.feature.world.XRayModule;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Block.class)
abstract class BlockMixin {
	@Inject(method = "shouldRenderFace", at = @At("HEAD"), cancellable = true)
	private static void nova$xrayFaces(BlockState state, BlockState neighbour, Direction direction, CallbackInfoReturnable<Boolean> info) {
		if (XRayModule.active) {
			info.setReturnValue(XRayModule.isVisible(state));
		}
	}
}
