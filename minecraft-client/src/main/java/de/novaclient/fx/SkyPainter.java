package de.novaclient.fx;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.textures.GpuTextureView;
import de.novaclient.Modules;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/** Draws a sky over the whole screen; blocks are drawn on top of it later. */
public final class SkyPainter {
	private static final Matrix4f TO_WORLD = new Matrix4f();
	private static final Matrix4f TO_SCREEN = new Matrix4f();
	private static final Matrix4f SCREEN = new Matrix4f();
	private static float turned;
	private static float leanX;
	private static float leanY;
	private static float turn;
	private static float slope = 0.7F;

	private SkyPainter() {
	}

	/** Remembers how this frame looks into the world. */
	static void setCamera(Matrix4fc projection, Matrix4fc rotation) {
		projection.mul(rotation, TO_SCREEN);
		TO_SCREEN.invert(TO_WORLD);
		slope = 1 / projection.m11();
	}

	/** Size of one pixel at a distance of one block. */
	static float pixel() {
		return 2 * slope / Math.max(1, Minecraft.getInstance().getMainRenderTarget().height);
	}

	/** From the screen (-1 to 1) to places relative to the camera. */
	static Matrix4fc toWorld() {
		return TO_WORLD;
	}

	static Matrix4fc toScreen() {
		return TO_SCREEN;
	}

	/**
	 * @param detail how fine the clouds are, from 2 to 5
	 * @param tint how much a picture takes on the accent color, from 0 to 1
	 * @param half draws in half the resolution, which needs only a quarter of the power
	 */
	public static void draw(SkyStyle style, int top, int horizon, int accent, float speed, float brightness, int detail, float stars, boolean half, float tint, float angle) {
		RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		// The whole sky turned around the vertical axis
		Matrix4f toSky = new Matrix4f().rotateY(angle).mul(TO_WORLD);
		if (style.picture() != null) {
			GpuTextureView picture = SkyPictures.get(style);
			if (picture != null) {
				// It turns once in about forty minutes.
				turn = (turn + AnimationManager.delta() * speed * 0.0004F) % 1;
				Passes.draw(FxPipelines.SKY_PICTURE, main, new FxUniforms()
						.matrix(toSky)
						.color(top, AnimationManager.time())
						.color(horizon, brightness)
						.color(accent, detail)
						.vec4(style.isBright() ? 0 : stars, style.stands() ? 0 : turn, tint, pixel()).upload(), picture);
				return;
			}
			// Until the picture is there, plain colors
			style = SkyStyle.GRADIENT;
			stars = 0;
		}
		FxUniforms uniforms = new FxUniforms()
				.matrix(toSky)
				.color(top, AnimationManager.time() * speed)
				.color(horizon, brightness)
				.color(accent, detail)
				.vec4(stars, 0, 0, 0);
		if (half) {
			RenderTarget small = Passes.target("small sky", (main.width + 1) / 2, (main.height + 1) / 2);
			Passes.draw(FxPipelines.sky(style), small, uniforms.upload());
			Passes.draw(FxPipelines.COPY, main, new FxUniforms().upload(), small.getColorTextureView());
		} else {
			Passes.draw(FxPipelines.sky(style), main, uniforms.upload());
		}
	}

	/** What the shader makes of a color at the horizon. */
	public static int atHorizon(SkyStyle style, int color, float brightness) {
		if (style.picture() != null) {
			return Colors.mix(0xFF000000, color, Math.min(1, brightness));
		}
		int result = 0xFF;
		for (int shift = 16; shift >= 0; shift -= 8) {
			float value = (color >> shift & 0xFF) / 255F * brightness;
			value += ((float) (1 - Math.exp(-value * 1.25)) - value) * 0.45F;
			result = result << 8 | Math.max(0, Math.min(255, Math.round(value * 255)));
		}
		return result;
	}

	/** The slowly turning background of the title screen, in the colors of the theme. */
	public static boolean drawTitleScreen() {
		if (!Modules.MENU_BACKGROUND.isEnabled()) {
			return false;
		}
		RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		turned += AnimationManager.delta() * 0.012F * Modules.MENU_BACKGROUND.speed();
		Minecraft client = Minecraft.getInstance();
		float wantedX = (float) Mth.clamp(client.mouseHandler.xpos() / Math.max(1, client.getWindow().getScreenWidth()) * 2 - 1, -1, 1) * Modules.MENU_BACKGROUND.mouse();
		float wantedY = (float) Mth.clamp(client.mouseHandler.ypos() / Math.max(1, client.getWindow().getScreenHeight()) * 2 - 1, -1, 1) * Modules.MENU_BACKGROUND.mouse();
		float step = 1 - (float) Math.exp(-AnimationManager.delta() * 4);
		leanX += (wantedX - leanX) * step;
		leanY += (wantedY - leanY) * step;
		SCREEN.setPerspective((float) Math.toRadians(75), (float) main.width / main.height, 0.05F, 100).rotateX(-0.42F + leanY * 0.6F).rotateY(turned + leanX);
		SCREEN.invert(TO_WORLD);
		int dark = ThemeManager.background();
		try {
			draw(Modules.MENU_BACKGROUND.style(), Colors.mix(dark, ThemeManager.primary(), 0.05F), Colors.mix(dark, ThemeManager.primary(), 0.22F),
					ThemeManager.primary(), 1, Modules.MENU_BACKGROUND.light(), 4, 1, true, 0, 0);
			return true;
		} catch (RuntimeException exception) {
			Fx.failed("title background", exception);
			Modules.MENU_BACKGROUND.setEnabled(false);
			return false;
		}
	}
}
