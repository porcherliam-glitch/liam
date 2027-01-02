package de.novaclient.fx;

import com.mojang.blaze3d.pipeline.RenderTarget;
import de.novaclient.ui.anim.AnimationManager;
import net.minecraft.client.Minecraft;

/** Effects on the finished picture of the world, before the HUD is drawn. */
public final class ScreenLook {
	private ScreenLook() {
	}

	/** @param strength share of the old picture that stays after a sixtieth of a second */
	public static void motionBlur(float strength) {
		RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		boolean fresh = !Passes.has("motion history", main.width, main.height);
		RenderTarget history = Passes.target("motion history", main.width, main.height);
		if (!fresh) {
			RenderTarget now = Passes.target("picture", main.width, main.height);
			Passes.copy(main, now);
			// The same look no matter how many pictures per second are drawn.
			float keep = (float) Math.pow(strength, AnimationManager.delta() * 60);
			Passes.draw(FxPipelines.MOTION, main, new FxUniforms().vec4(keep, 0, 0, 0).upload(), now.getColorTextureView(),
					history.getColorTextureView());
		}
		Passes.copy(main, history);
	}

	public static void endMotionBlur() {
		Passes.free("motion history");
	}

	public static void grade(float bloom, float threshold, float saturation, float contrast, float vignette, float warmth, int tint, float tintAmount) {
		RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		RenderTarget now = Passes.target("picture", main.width, main.height);
		Passes.copy(main, now);
		int width = main.width / 4;
		int height = main.height / 4;
		RenderTarget shine = Passes.target("bloom", width, height);
		if (bloom > 0) {
			RenderTarget helper = Passes.target("bloom helper", width, height);
			Passes.draw(FxPipelines.BRIGHT, shine, new FxUniforms().vec4(1F / main.width, 1F / main.height, threshold, 0).upload(),
					now.getColorTextureView());
			Passes.blur(shine, helper, 1);
			Passes.blur(shine, helper, 2);
			Passes.blur(shine, helper, 3);
		}
		FxUniforms uniforms = new FxUniforms()
				.vec4(bloom, saturation, contrast, vignette)
				.vec4(warmth, tintAmount, (float) main.width / main.height, 0)
				.color(tint, 1);
		Passes.draw(FxPipelines.GRADE, main, uniforms.upload(), now.getColorTextureView(), shine.getColorTextureView());
	}

	/** @param seed changes the pattern of the lines */
	public static void impact(float aberration, float rush, float flash, float zoom, float split, float lines, float seed, int tint) {
		RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		RenderTarget now = Passes.target("picture", main.width, main.height);
		Passes.copy(main, now);
		FxUniforms uniforms = new FxUniforms()
				.vec4(aberration, rush, flash, zoom)
				.vec4(split, lines, seed, (float) main.width / main.height)
				.color(tint, 1);
		Passes.draw(FxPipelines.IMPACT, main, uniforms.upload(), now.getColorTextureView());
	}
}
