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

	/**
	 * How the picture looks.
	 *
	 * @param shadows color of dark places, lights of bright ones; their opacity says how strong
	 * @param fade lifts black to gray, as on old photos
	 * @param steps more than one for flat colors with lines, as in a comic
	 */
	public record Grade(float bloom, float threshold, float saturation, float contrast, float vignette, float warmth, int tint, float tintAmount, float sharpen, float grain, float fringe,
			float bars, int shadows, int lights, float fade, float steps) {
	}

	public static void grade(Grade look) {
		RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		RenderTarget now = Passes.target("picture", main.width, main.height);
		Passes.copy(main, now);
		int width = main.width / 4;
		int height = main.height / 4;
		RenderTarget shine = Passes.target("bloom", width, height);
		if (look.bloom > 0) {
			RenderTarget helper = Passes.target("bloom helper", width, height);
			Passes.draw(FxPipelines.BRIGHT, shine, new FxUniforms().vec4(1F / main.width, 1F / main.height, look.threshold, 0).upload(),
					now.getColorTextureView());
			Passes.blur(shine, helper, 1);
			Passes.blur(shine, helper, 2);
			Passes.blur(shine, helper, 3);
		}
		float scale = Math.max(1, main.height / 1080F);
		FxUniforms uniforms = new FxUniforms()
				.vec4(look.bloom, look.saturation, look.contrast, look.vignette)
				.vec4(look.warmth, look.tintAmount, (float) main.width / main.height, AnimationManager.time())
				.color(look.tint, 1)
				.vec4(look.sharpen, look.grain, look.fringe, look.bars)
				.color(look.shadows, (look.shadows >>> 24) / 255F)
				.color(look.lights, (look.lights >>> 24) / 255F)
				.vec4(scale / main.width, scale / main.height, look.fade, look.steps);
		Passes.draw(FxPipelines.GRADE, main, uniforms.upload(), now.getColorTextureView(), shine.getColorTextureView());
	}

	/** @param seed changes the pattern of the lines */
	public static void impact(float aberration, float rush, float flash, float zoom, float split, float lines, float seed, int tint, float glitch, float shatter) {
		RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		RenderTarget now = Passes.target("picture", main.width, main.height);
		Passes.copy(main, now);
		FxUniforms uniforms = new FxUniforms()
				.vec4(aberration, rush, flash, zoom)
				.vec4(split, lines, seed, (float) main.width / main.height)
				.color(tint, 1)
				.vec4(glitch, shatter, AnimationManager.time(), 0);
		Passes.draw(FxPipelines.IMPACT, main, uniforms.upload(), now.getColorTextureView());
	}
}
