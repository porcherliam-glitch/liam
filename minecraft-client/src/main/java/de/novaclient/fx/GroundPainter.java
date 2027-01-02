package de.novaclient.fx;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import de.novaclient.ui.anim.AnimationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Effects that need to know the shape of the world: ground, dark corners and rays of light. */
public final class GroundPainter {
	/** Columns of blocks whose height is known, centered on the camera. */
	private static final int MAP = 128;
	private static final int MAP_TICKS = 10;

	private static DynamicTexture heights;
	private static int mapX;
	private static int mapZ;
	private static long mapTick;
	private static ClientLevel mapLevel;
	private static final int[] next = new int[MAP * MAP];
	private static int nextX;
	private static int nextZ;
	private static int column = MAP;

	private GroundPainter() {
	}

	/** Measures the heights again and again, a few columns in every picture, so that no single picture takes longer. */
	private static void updateHeights(Minecraft client, Vec3 camera) {
		int x = Mth.floor(camera.x) - MAP / 2;
		int z = Mth.floor(camera.z) - MAP / 2;
		if (heights == null) {
			heights = new DynamicTexture(() -> "NOVA heights", new NativeImage(MAP, MAP, false));
		}
		boolean jumped = mapLevel != client.level || Math.abs(x - mapX) > MAP / 4 || Math.abs(z - mapZ) > MAP / 4;
		if (jumped || column >= MAP && client.level.getGameTime() - mapTick >= MAP_TICKS) {
			mapLevel = client.level;
			nextX = x;
			nextZ = z;
			column = 0;
			mapTick = client.level.getGameTime();
		}
		if (column >= MAP) {
			return;
		}
		int until = jumped ? MAP : Math.min(MAP, column + 8);
		for (; column < until; column++) {
			for (int dz = 0; dz < MAP; dz++) {
				next[column * MAP + dz] = client.level.getHeight(Heightmap.Types.MOTION_BLOCKING, nextX + column, nextZ + dz) + 512;
			}
		}
		if (column >= MAP) {
			NativeImage image = heights.getPixels();
			for (int i = 0; i < next.length; i++) {
				image.setPixel(i / MAP, i % MAP, 0xFF000000 | (next[i] >> 8 & 0xFF) << 16 | (next[i] & 0xFF) << 8);
			}
			mapX = nextX;
			mapZ = nextZ;
			heights.upload();
		}
	}

	/**
	 * @param style 0 snow, 1 wet, 2 neon grid, 3 another color
	 * @param outsideOnly leaves everything under a roof as it is
	 */
	public static void ground(int style, float amount, float gloss, boolean outsideOnly, int tint, int second, int horizon, int top, float one, float two, float three) {
		Minecraft client = Minecraft.getInstance();
		Vec3 camera = client.gameRenderer.getMainCamera().position();
		updateHeights(client, camera);
		RenderTarget main = client.getMainRenderTarget();
		RenderTarget now = Passes.target("picture", main.width, main.height);
		Passes.copy(main, now);
		FxUniforms uniforms = new FxUniforms()
				.matrix(SkyPainter.toWorld())
				// Large coordinates would lose their digits behind the point.
				.vec4((float) Mth.positiveModulo(camera.x, 1024), (float) Mth.positiveModulo(camera.y, 1024), (float) Mth.positiveModulo(camera.z, 1024), AnimationManager.time())
				.vec4(style, amount, gloss, outsideOnly ? 1 : 0)
				.color(tint, 1)
				.color(horizon, 1)
				.color(top, 1)
				.vec4((float) (mapX - camera.x), (float) (mapZ - camera.z), (float) camera.y, 0)
				.matrix(SkyPainter.toScreen())
				.vec4(one, two, three, 0)
				.color(second, 1);
		Passes.draw(FxPipelines.GROUND, main, uniforms.upload(), now.getColorTextureView(), main.getDepthTextureView(), heights.getTextureView());
	}

	/** Keeps the distance of everything below the water, which is drawn next. */
	public static void beforeWater() {
		RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		Passes.draw(FxPipelines.DEPTH, Passes.target("below water", main.width, main.height), new FxUniforms().upload(), main.getDepthTextureView());
	}

	/** Waves, reflections and depth for the water that was just drawn. */
	public static void water(float waves, float gloss, float plankton, int tint, int horizon, int top, Vector3f sun, int sunColor) {
		Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().position();
		RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		if (!Passes.has("below water", main.width, main.height)) {
			return;
		}
		RenderTarget below = Passes.target("below water", main.width, main.height);
		RenderTarget now = Passes.target("picture", main.width, main.height);
		Passes.copy(main, now);
		FxUniforms uniforms = new FxUniforms()
				.matrix(SkyPainter.toWorld())
				.vec4((float) Mth.positiveModulo(camera.x, 1024), (float) Mth.positiveModulo(camera.y, 1024), (float) Mth.positiveModulo(camera.z, 1024), AnimationManager.time())
				.vec4(4, waves, gloss, 0)
				.color(tint, 1)
				.color(horizon, 1)
				.color(top, 1)
				.vec4(0, 0, 0, plankton)
				.matrix(SkyPainter.toScreen())
				.vec4(sun == null ? 0 : sun.x, sun == null ? 1 : sun.y, sun == null ? 0 : sun.z, sun == null ? 0 : 1)
				.color(sunColor, 1);
		Passes.draw(FxPipelines.GROUND, main, uniforms.upload(), now.getColorTextureView(), main.getDepthTextureView(), below.getColorTextureView());
	}

	/** @param sun direction towards the light, or null for no rays */
	public static void shade(float corners, float radius, float rays, Vector3f sun, int sunColor) {
		RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		float sunX = 0;
		float sunY = 0;
		float visible = 0;
		if (sun != null && rays > 0) {
			Vector4f clip = SkyPainter.toScreen().transform(new Vector4f(sun.x * 100, sun.y * 100, sun.z * 100, 1));
			if (clip.w > 0) {
				sunX = clip.x / clip.w * 0.5F + 0.5F;
				sunY = clip.y / clip.w * 0.5F + 0.5F;
				float outside = Math.max(Math.abs(sunX - 0.5F), Math.abs(sunY - 0.5F));
				visible = Mth.clamp((1.1F - outside) * 2.5F, 0, 1) * Mth.clamp(sun.y * 8 + 0.6F, 0, 1);
			}
		}
		int width = main.width / 2;
		int height = main.height / 2;
		RenderTarget small = Passes.target("shade", width, height);
		RenderTarget helper = Passes.target("shade helper", width, height);
		FxUniforms uniforms = new FxUniforms().matrix(SkyPainter.toWorld()).vec4(sunX, sunY, visible, (float) main.width / main.height).vec4(radius, 0, 0, 0);
		Passes.draw(FxPipelines.SHADE, small, uniforms.upload(), main.getDepthTextureView());
		Passes.blur(small, helper, 1);
		RenderTarget now = Passes.target("picture", main.width, main.height);
		Passes.copy(main, now);
		Passes.draw(FxPipelines.SHADE_MIX, main, new FxUniforms().vec4(corners, rays, 0, 0).color(sunColor, 1).upload(), now.getColorTextureView(),
				small.getColorTextureView());
	}

	/** Everything much further away than the focus gets soft. Call before the hand is drawn. */
	public static void focus(float strength, float focus, int wide) {
		RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		RenderTarget now = Passes.target("picture", main.width, main.height);
		Passes.copy(main, now);
		int width = main.width / 2;
		int height = main.height / 2;
		RenderTarget soft = Passes.target("focus", width, height);
		RenderTarget helper = Passes.target("focus helper", width, height);
		Passes.draw(FxPipelines.COPY, soft, new FxUniforms().upload(), now.getColorTextureView());
		for (int i = 1; i <= wide; i++) {
			Passes.blur(soft, helper, i * 0.8F);
		}
		Passes.draw(FxPipelines.FOCUS, main, new FxUniforms().matrix(SkyPainter.toWorld()).vec4(strength, focus, 0, 0).upload(), now.getColorTextureView(), soft.getColorTextureView(), main.getDepthTextureView());
	}
}
