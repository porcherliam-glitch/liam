package de.novaclient.fx;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;

/** Full screen passes and the pictures they write to. */
final class Passes {
	private static final Map<String, TextureTarget> TARGETS = new HashMap<>();

	private Passes() {
	}

	/** A picture of the given size; its old content is lost when the size changes. */
	static RenderTarget target(String name, int width, int height) {
		int safeWidth = Math.max(1, width);
		int safeHeight = Math.max(1, height);
		TextureTarget target = TARGETS.get(name);
		if (target == null) {
			target = new TextureTarget("NOVA " + name, safeWidth, safeHeight, false);
			TARGETS.put(name, target);
		} else if (target.width != safeWidth || target.height != safeHeight) {
			target.resize(safeWidth, safeHeight);
		}
		return target;
	}

	/** True if the picture exists in this size, so its content from the last frame can be used. */
	static boolean has(String name, int width, int height) {
		TextureTarget target = TARGETS.get(name);
		return target != null && target.width == width && target.height == height;
	}

	static void free(String name) {
		TextureTarget target = TARGETS.remove(name);
		if (target != null) {
			target.destroyBuffers();
		}
	}

	static void draw(RenderPipeline pipeline, RenderTarget to, GpuBufferSlice uniforms, GpuTextureView... textures) {
		try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder()
				.createRenderPass(() -> "NOVA " + pipeline.getLocation().getPath(), to.getColorTextureView(), OptionalInt.empty())) {
			pass.setPipeline(pipeline);
			pass.setUniform("NovaFx", uniforms);
			for (int i = 0; i < textures.length; i++) {
				pass.bindTexture("Sampler" + i, textures[i], RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
			}
			pass.draw(0, 3);
		}
	}

	/** Copies the whole picture; both must have the same size. */
	static void copy(RenderTarget from, RenderTarget to) {
		RenderSystem.getDevice().createCommandEncoder()
				.copyTextureToTexture(from.getColorTexture(), to.getColorTexture(), 0, 0, 0, 0, 0, from.width, from.height);
	}

	/** Blurs in both directions; {@code spread} is the distance between samples in pixels. */
	static void blur(RenderTarget picture, RenderTarget helper, float spread) {
		draw(FxPipelines.BLUR, helper, new FxUniforms().vec4(spread / picture.width, 0, 0, 0).upload(), picture.getColorTextureView());
		draw(FxPipelines.BLUR, picture, new FxUniforms().vec4(0, spread / picture.height, 0, 0).upload(), helper.getColorTextureView());
	}
}
