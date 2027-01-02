package de.novaclient.ui.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import de.novaclient.NovaClient;
import net.minecraft.client.renderer.RenderPipelines;

/** The shader and vertex layout used for everything the client draws on screen. */
public final class UiPipeline {
	/** Also used by the effects in the world. */
	public static final VertexFormat FORMAT = VertexFormat.builder()
			.add("Position", VertexFormatElement.POSITION)
			.add("Color", VertexFormatElement.COLOR)
			.add("UV0", VertexFormatElement.UV0)
			.add("UV1", VertexFormatElement.UV1)
			.add("UV2", VertexFormatElement.UV2)
			.add("LineWidth", VertexFormatElement.LINE_WIDTH)
			.build();

	static final RenderPipeline UI = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
			.withLocation(NovaClient.id("pipeline/ui"))
			.withVertexShader(NovaClient.id("core/ui"))
			.withFragmentShader(NovaClient.id("core/ui"))
			.withSampler("Sampler0")
			.withBlend(BlendFunction.TRANSLUCENT)
			.withVertexFormat(FORMAT, VertexFormat.Mode.QUADS)
			.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
			.withDepthWrite(false)
			.build());

	/** Windows of Minecraft without their gray plate. */
	public static final RenderPipeline DARK = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
			.withLocation(NovaClient.id("pipeline/gui_dark"))
			.withFragmentShader(NovaClient.id("core/gui_dark"))
			.build());

	private UiPipeline() {
	}

	/** Must run before the game compiles its shaders. */
	public static void init() {
		// Loading the class registers the pipeline.
	}
}
