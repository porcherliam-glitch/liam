package de.novaclient.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.novaclient.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
abstract class ScreenEffectRendererMixin {
	@Inject(method = "renderFire", at = @At("HEAD"), cancellable = true)
	private static void nova$noFire(PoseStack pose, MultiBufferSource buffers, TextureAtlasSprite sprite, CallbackInfo info) {
		if (Modules.REMOVALS.fire() || Modules.NO_FLAME.isGone()) {
			info.cancel();
		}
	}

	@ModifyVariable(method = "renderFire", at = @At("HEAD"), argsOnly = true)
	private static TextureAtlasSprite nova$soulFire(TextureAtlasSprite sprite) {
		return Modules.CUSTOM_FLAME.sprite(sprite);
	}

	@ModifyArg(method = "renderFire", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"), index = 1)
	private static float nova$lowFire(float y) {
		return y - Modules.CUSTOM_FLAME.sinks();
	}

	@ModifyArg(method = "renderFire", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;setColor(FFFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;"), index = 3)
	private static float nova$clearFire(float alpha) {
		return Modules.CUSTOM_FLAME.opacity(alpha);
	}

	@Inject(method = "renderWater", at = @At("HEAD"), cancellable = true)
	private static void nova$noWater(Minecraft client, PoseStack pose, MultiBufferSource buffers, CallbackInfo info) {
		if (Modules.REMOVALS.water()) {
			info.cancel();
		}
	}

	@Inject(method = "displayItemActivation", at = @At("HEAD"), cancellable = true)
	private void nova$noTotem(ItemStack stack, RandomSource random, CallbackInfo info) {
		if (Modules.REMOVALS.totem()) {
			info.cancel();
		}
	}
}
