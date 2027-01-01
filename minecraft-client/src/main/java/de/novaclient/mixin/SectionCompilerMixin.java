package de.novaclient.mixin;

import java.util.Map;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.mojang.blaze3d.vertex.BufferBuilder;
import de.novaclient.Modules;
import de.novaclient.feature.world.XRayModule;
import de.novaclient.fx.Foliage;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.client.renderer.chunk.VisGraph;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SectionCompiler.class)
abstract class SectionCompilerMixin {
	// Nothing may hide the chunk behind it while we look through the walls.
	@WrapWithCondition(method = "compile",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/chunk/VisGraph;setOpaque(Lnet/minecraft/core/BlockPos;)V"))
	private boolean nova$xrayOcclusion(VisGraph graph, BlockPos pos) {
		return !XRayModule.active;
	}

	// Every block begins with this call. What was added since the last one belongs to the block before.
	@ModifyExpressionValue(method = "compile", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/chunk/RenderSectionRegion;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
	private BlockState nova$nextBlock(BlockState state, @Local Map<ChunkSectionLayer, BufferBuilder> layers, @Local(ordinal = 2) BlockPos pos,
			@Share("plant") LocalRef<BlockState> plant, @Share("place") LocalRef<BlockPos> place, @Share("counts") LocalRef<int[]> counts) {
		nova$finish(layers, plant, place, counts);
		if (Modules.WAVING_FOLIAGE.isEnabled() && Foliage.isPlant(state)) {
			plant.set(state);
			place.set(pos.immutable());
			counts.set(Foliage.counts(layers));
		}
		return state;
	}

	@Inject(method = "compile", at = @At(value = "INVOKE", target = "Ljava/util/Map;entrySet()Ljava/util/Set;"))
	private void nova$lastBlock(CallbackInfoReturnable<SectionCompiler.Results> info, @Local Map<ChunkSectionLayer, BufferBuilder> layers,
			@Share("plant") LocalRef<BlockState> plant, @Share("place") LocalRef<BlockPos> place, @Share("counts") LocalRef<int[]> counts) {
		nova$finish(layers, plant, place, counts);
	}

	@Unique
	private static void nova$finish(Map<ChunkSectionLayer, BufferBuilder> layers, LocalRef<BlockState> plant, LocalRef<BlockPos> place, LocalRef<int[]> counts) {
		if (plant.get() != null) {
			Foliage.mark(layers, counts.get(), plant.get(), place.get());
			plant.set(null);
		}
	}
}
