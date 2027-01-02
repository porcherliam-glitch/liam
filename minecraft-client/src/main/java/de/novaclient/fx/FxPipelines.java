package de.novaclient.fx;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import de.novaclient.NovaClient;
import de.novaclient.ui.render.UiPipeline;
import net.minecraft.client.renderer.RenderPipelines;

/**
 * The shaders of all effects. They are compiled on first use, so an effect that a graphics driver cannot
 * handle never stops the game from starting.
 */
final class FxPipelines {
	static final RenderPipeline WORLD = world("world", DepthTestFunction.LEQUAL_DEPTH_TEST);
	static final RenderPipeline WORLD_THROUGH_WALLS = world("world_through_walls", DepthTestFunction.NO_DEPTH_TEST);

	static final RenderPipeline MODEL = model("model", true);
	/** For glass and light: what is behind stays visible. */
	static final RenderPipeline MODEL_GLASS = model("model_glass", false);

	private static final RenderPipeline[] SKIES = new RenderPipeline[SkyStyle.values().length];
	/** A panorama that goes all around. */
	static final RenderPipeline SKY_PICTURE = RenderPipeline.builder()
			.withLocation(NovaClient.id("pipeline/fx_sky_picture"))
			.withVertexShader(NovaClient.id("core/fx_sky"))
			.withFragmentShader(NovaClient.id("core/fx_sky_picture"))
			.withSampler("Sampler0")
			.withUniform("NovaFx", UniformType.UNIFORM_BUFFER)
			.withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
			.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
			.withDepthWrite(false)
			.withoutBlend()
			.build();
	static final RenderPipeline COPY = screen("copy", 1, null);
	static final RenderPipeline BLUR = screen("blur", 1, null);
	static final RenderPipeline GLOW = screen("glow", 2, BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA);
	static final RenderPipeline HAND_MASK = screen("hand_mask", 1, null);
	static final RenderPipeline MOTION = screen("motion", 2, null);
	static final RenderPipeline BRIGHT = screen("bright", 1, null);
	static final RenderPipeline GRADE = screen("grade", 2, null);

	static final RenderPipeline IMPACT = screen("impact", 1, null);
	static final RenderPipeline GROUND = screen("ground", 3, null);
	static final RenderPipeline DEPTH = screen("depth", 1, null);
	static final RenderPipeline ECHO = screen("echo", 3, null);
	static final RenderPipeline SHADE = screen("shade", 1, null);
	static final RenderPipeline FOCUS = screen("focus", 3, null);
	static final RenderPipeline SHADE_MIX = screen("shade_mix", 2, null);

	private FxPipelines() {
	}

	private static RenderPipeline world(String name, DepthTestFunction depth) {
		return RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
				.withLocation(NovaClient.id("pipeline/fx_" + name))
				.withVertexShader(NovaClient.id("core/fx"))
				.withFragmentShader(NovaClient.id("core/fx"))
				.withSampler("Sampler0")
				.withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)
				.withVertexFormat(UiPipeline.FORMAT, VertexFormat.Mode.QUADS)
				.withDepthTestFunction(depth)
				.withDepthWrite(false)
				.withCull(false)
				.build();
	}

	private static RenderPipeline model(String name, boolean solid) {
		return RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
				.withLocation(NovaClient.id("pipeline/fx_" + name))
				.withVertexShader(NovaClient.id("core/fx_mesh"))
				.withFragmentShader(NovaClient.id("core/fx_mesh"))
				.withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)
				.withVertexFormat(Model3d.FORMAT, VertexFormat.Mode.TRIANGLES)
				.withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
				.withDepthWrite(solid)
				.withCull(false)
				.build();
	}

	private static RenderPipeline screen(String name, int textures, BlendFunction blend) {
		RenderPipeline.Builder builder = RenderPipeline.builder()
				.withLocation(NovaClient.id("pipeline/fx_" + name))
				.withVertexShader(NovaClient.id("core/fx_screen"))
				.withFragmentShader(NovaClient.id("core/fx_" + name))
				.withUniform("NovaFx", UniformType.UNIFORM_BUFFER)
				.withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
				.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
				.withDepthWrite(false);
		for (int i = 0; i < textures; i++) {
			builder.withSampler("Sampler" + i);
		}
		if (blend == null) {
			builder.withoutBlend();
		} else {
			// The picture of the game stays opaque.
			builder.withBlend(blend).withColorWrite(true, false);
		}
		return builder.build();
	}

	/** Every sky is its own small shader, so none pays for the others. */
	static RenderPipeline sky(SkyStyle style) {
		int index = style.ordinal();
		if (SKIES[index] == null) {
			SKIES[index] = RenderPipeline.builder()
					.withLocation(NovaClient.id("pipeline/fx_sky_" + index))
					.withVertexShader(NovaClient.id("core/fx_sky"))
					.withFragmentShader(NovaClient.id("core/fx_sky"))
					.withShaderDefine("SKY_STYLE", index)
					.withUniform("NovaFx", UniformType.UNIFORM_BUFFER)
					.withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
					.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
					.withDepthWrite(false)
					.withoutBlend()
					.build();
		}
		return SKIES[index];
	}
}
