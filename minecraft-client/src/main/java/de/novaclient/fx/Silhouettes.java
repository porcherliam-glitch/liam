package de.novaclient.fx;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.textures.GpuTextureView;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;

/** Makes shapes glow: used for creatures seen through walls and for your own hand. */
public final class Silhouettes {
	/** Names of the patterns; the order is the number used in {@code fx_glow.fsh}. */
	public static final String[] STYLES = {"Nur Leuchten", "Farbe", "Hologramm", "Nebel", "Glas", "Farbverlauf", "Sternenhimmel", "Feuer", "Regenbogen", "Wellen"};

	private static boolean flip;

	private Silhouettes() {
	}

	/**
	 * @param mask picture with colored silhouettes on a transparent ground
	 * @param style index in {@link #STYLES}
	 */
	public static void draw(GpuTextureView mask, String name, int style, NumberSetting edge, NumberSetting light, NumberSetting fill) {
		RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		// Blurring a small picture is cheaper and gives softer light.
		int width = main.width / 3;
		int height = main.height / 3;
		RenderTarget soft = Passes.target(name, width, height);
		RenderTarget helper = Passes.target("blur helper", width, height);
		Passes.draw(FxPipelines.COPY, soft, new FxUniforms().upload(), mask);
		Passes.blur(soft, helper, 1);
		Passes.blur(soft, helper, 1.8F);
		float scale = Math.max(1, main.height / 1080F);
		FxUniforms uniforms = new FxUniforms()
				.vec4(edge.asFloat() * scale, light.asFloat() / 100, fill.asFloat() / 100, style)
				.vec4(1F / main.width, 1F / main.height, AnimationManager.time(), (float) main.width / main.height)
				.color(ThemeManager.secondary(), 1);
		Passes.draw(FxPipelines.GLOW, main, uniforms.upload(), mask, soft.getColorTextureView());
	}

	/** Call directly after the hand was drawn. Keeps its shape for a while and draws the old ones. */
	public static void echo(int color, int second, float length, float strength) {
		RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		RenderTarget mask = Passes.target("hand", main.width, main.height);
		Passes.draw(FxPipelines.HAND_MASK, mask, new FxUniforms().color(color, 1).upload(), main.getDepthTextureView());
		int width = main.width / 2;
		int height = main.height / 2;
		flip = !flip;
		RenderTarget old = Passes.target(flip ? "echo a" : "echo b", width, height);
		RenderTarget traces = Passes.target(flip ? "echo b" : "echo a", width, height);
		float delta = Math.min(0.1F, AnimationManager.delta());
		float keep = (float) Math.exp(-delta * 6.5F / length);
		Passes.draw(FxPipelines.ECHO, traces, new FxUniforms().vec4(0, keep, delta * 0.10F, 0).upload(), old.getColorTextureView(), mask.getColorTextureView(), mask.getColorTextureView());
		RenderTarget now = Passes.target("picture", main.width, main.height);
		Passes.copy(main, now);
		Passes.draw(FxPipelines.ECHO, main, new FxUniforms().vec4(1, 0, 0, strength).color(second, 1).color(color, 1).upload(), now.getColorTextureView(), traces.getColorTextureView(),
				mask.getColorTextureView());
	}

	/** Call directly after the hand was drawn: its depth picture contains nothing else then. */
	public static void drawHand(int color, int style, NumberSetting edge, NumberSetting light, NumberSetting fill) {
		RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		RenderTarget mask = Passes.target("hand", main.width, main.height);
		Passes.draw(FxPipelines.HAND_MASK, mask, new FxUniforms().color(color, 1).upload(), main.getDepthTextureView());
		draw(mask.getColorTextureView(), "hand light", style, edge, light, fill);
	}
}
