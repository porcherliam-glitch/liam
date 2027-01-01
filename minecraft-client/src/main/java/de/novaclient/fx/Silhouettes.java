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
	public static final String[] STYLES = {"Nur Leuchten", "Farbe", "Hologramm", "Nebel", "Glas", "Farbverlauf"};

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

	/** Call directly after the hand was drawn: its depth picture contains nothing else then. */
	public static void drawHand(int color, int style, NumberSetting edge, NumberSetting light, NumberSetting fill) {
		RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		RenderTarget mask = Passes.target("hand", main.width, main.height);
		Passes.draw(FxPipelines.HAND_MASK, mask, new FxUniforms().color(color, 1).upload(), main.getDepthTextureView());
		draw(mask.getColorTextureView(), "hand light", style, edge, light, fill);
	}
}
