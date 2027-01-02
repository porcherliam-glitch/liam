package de.novaclient.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import de.novaclient.ui.render.UiPipeline;
import de.novaclient.ui.skin.Skin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets the client draw the interface of the game in its own style. */
@Mixin(GuiGraphics.class)
abstract class GuiGraphicsMixin {
	@Inject(method = "blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V", at = @At("HEAD"), cancellable = true)
	private void nova$sprite(RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height, int color, CallbackInfo info) {
		if (pipeline != UiPipeline.DARK && Skin.sprite((GuiGraphics) (Object) this, sprite, x, y, width, height, color)) {
			info.cancel();
		}
	}

	@Inject(method = "blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIIII)V", at = @At("HEAD"), cancellable = true)
	private void nova$partOfSprite(RenderPipeline pipeline, Identifier sprite, int fullWidth, int fullHeight, int u, int v, int x, int y, int width, int height, int color,
			CallbackInfo info) {
		if (pipeline != UiPipeline.DARK && Skin.part((GuiGraphics) (Object) this, sprite, u, v, x, y, width, height, fullWidth, fullHeight, color)) {
			info.cancel();
		}
	}

	@Inject(method = "innerBlit", at = @At("HEAD"), cancellable = true)
	private void nova$texture(RenderPipeline pipeline, Identifier texture, int left, int right, int top, int bottom, float u0, float u1, float v0, float v1, int color,
			CallbackInfo info) {
		if (Skin.texture((GuiGraphics) (Object) this, texture, left, right, top, bottom)) {
			info.cancel();
		}
	}

	@ModifyVariable(method = "innerBlit", at = @At("HEAD"), argsOnly = true)
	private RenderPipeline nova$withoutPlate(RenderPipeline pipeline, @Local(argsOnly = true) Identifier texture) {
		return pipeline == RenderPipelines.GUI_TEXTURED && Skin.isPlate(texture) ? UiPipeline.DARK : pipeline;
	}

	@ModifyVariable(method = "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V", at = @At("HEAD"), argsOnly = true, ordinal = 2)
	private int nova$letters(int color) {
		return Skin.text(color);
	}
}
