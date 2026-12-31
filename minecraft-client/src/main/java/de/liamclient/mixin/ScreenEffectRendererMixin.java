package de.liamclient.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.liamclient.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
abstract class ScreenEffectRendererMixin {
	@Inject(method = "renderFire", at = @At("HEAD"), cancellable = true)
	private static void liamclient$noFire(PoseStack pose, MultiBufferSource buffers, TextureAtlasSprite sprite, CallbackInfo info) {
		if (Modules.REMOVALS.fire()) {
			info.cancel();
		}
	}

	@Inject(method = "renderWater", at = @At("HEAD"), cancellable = true)
	private static void liamclient$noWater(Minecraft client, PoseStack pose, MultiBufferSource buffers, CallbackInfo info) {
		if (Modules.REMOVALS.water()) {
			info.cancel();
		}
	}
}
