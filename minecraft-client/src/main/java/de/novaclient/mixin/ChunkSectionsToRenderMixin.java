package de.novaclient.mixin;

import com.mojang.blaze3d.textures.GpuSampler;
import de.novaclient.fx.Fx;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkSectionsToRender.class)
abstract class ChunkSectionsToRenderMixin {
	@Inject(method = "renderGroup", at = @At("HEAD"))
	private void nova$beforeWater(ChunkSectionLayerGroup group, GpuSampler sampler, CallbackInfo info) {
		if (group == ChunkSectionLayerGroup.TRANSLUCENT) {
			Fx.beforeWater();
		}
	}

	@Inject(method = "renderGroup", at = @At("TAIL"))
	private void nova$afterTerrain(ChunkSectionLayerGroup group, GpuSampler sampler, CallbackInfo info) {
		if (group == ChunkSectionLayerGroup.OPAQUE) {
			Fx.afterTerrain();
		} else if (group == ChunkSectionLayerGroup.TRANSLUCENT) {
			Fx.afterWater();
		}
	}
}
