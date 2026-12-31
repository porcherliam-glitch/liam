package de.liamclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.liamclient.visual.XRayModule;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class BlockStateMixin {
	@ModifyReturnValue(method = "getRenderShape", at = @At("RETURN"))
	private RenderShape liamclient$xrayHide(RenderShape shape) {
		if (XRayModule.active && !XRayModule.isVisible((BlockState) (Object) this)) {
			return RenderShape.INVISIBLE;
		}
		return shape;
	}
}
