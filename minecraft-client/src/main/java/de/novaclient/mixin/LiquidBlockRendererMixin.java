package de.novaclient.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import de.novaclient.feature.world.XRayModule;
import net.minecraft.client.renderer.block.LiquidBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LiquidBlockRenderer.class)
abstract class LiquidBlockRendererMixin {
	// Lava stays visible: you want to know where it is.
	@Inject(method = "tesselate", at = @At("HEAD"), cancellable = true)
	private void nova$xrayWater(BlockAndTintGetter level, BlockPos pos, VertexConsumer consumer, BlockState state, FluidState fluid,
			CallbackInfo info) {
		if (XRayModule.active && !fluid.is(FluidTags.LAVA)) {
			info.cancel();
		}
	}
}
