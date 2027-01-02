package de.novaclient.mixin;

import de.novaclient.Modules;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
abstract class BlockItemMixin {
	@Inject(method = "placeBlock", at = @At("RETURN"))
	private void nova$record(BlockPlaceContext context, BlockState state, CallbackInfoReturnable<Boolean> info) {
		if (info.getReturnValueZ() && context.getLevel().isClientSide()) {
			Modules.BUILD_RECORDER.onPlaced(context.getClickedPos(), state);
		}
	}
}
