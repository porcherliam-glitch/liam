package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import de.novaclient.feature.world.XRayModule;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.client.renderer.chunk.VisGraph;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SectionCompiler.class)
abstract class SectionCompilerMixin {
	// Nothing may hide the chunk behind it while we look through the walls.
	@WrapWithCondition(method = "compile",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/chunk/VisGraph;setOpaque(Lnet/minecraft/core/BlockPos;)V"))
	private boolean nova$xrayOcclusion(VisGraph graph, BlockPos pos) {
		return !XRayModule.active;
	}
}
