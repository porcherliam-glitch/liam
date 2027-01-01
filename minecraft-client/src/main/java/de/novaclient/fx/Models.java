package de.novaclient.fx;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.DynamicUniforms;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Collects all 3D models of a frame and draws them together. */
final class Models {
	/** Fur is drawn in this many layers on top of each other. */
	private static final int FUR_LAYERS = 12;

	private record Entry(Model3d.Mesh mesh, Matrix4f place, Vector4f color, Vector3f look, float distance) {
	}

	private record Draw(Model3d.Mesh mesh, int first, int count, boolean glass) {
	}

	private final List<Entry> entries = new ArrayList<>();

	void begin() {
		entries.clear();
	}

	/**
	 * @param place model to world, relative to the camera
	 * @param light brightness of the surroundings from 0 to 1
	 * @param glowing draws the shape as pure light
	 */
	void add(Model3d model, Matrix4fc place, int color, float time, float light, boolean glowing) {
		float alpha = (color >>> 24) / 255F;
		if (alpha <= 0.01F) {
			return;
		}
		entries.add(new Entry(model.mesh(), new Matrix4f(place), new Vector4f((color >> 16 & 0xFF) / 255F, (color >> 8 & 0xFF) / 255F, (color & 0xFF) / 255F, alpha),
				new Vector3f(time, light, glowing ? 1 : 0), place.m30() * place.m30() + place.m31() * place.m31() + place.m32() * place.m32()));
	}

	int triangles() {
		int sum = 0;
		for (Entry entry : entries) {
			sum += (entry.mesh.solid() + entry.mesh.fur() * (FUR_LAYERS + 1) + entry.mesh.glass()) / 3;
		}
		return sum;
	}

	int count() {
		return entries.size();
	}

	void finish(RenderTarget target) {
		if (entries.isEmpty()) {
			return;
		}
		// Glass needs to be drawn from back to front.
		entries.sort(Comparator.comparingDouble((Entry entry) -> entry.distance).reversed());
		List<Draw> draws = new ArrayList<>();
		List<DynamicUniforms.Transform> transforms = new ArrayList<>();
		for (Entry entry : entries) {
			if (entry.mesh.solid() > 0) {
				draws.add(new Draw(entry.mesh, 0, entry.mesh.solid(), false));
				transforms.add(transform(entry, 0));
			}
			for (int layer = 0; layer <= FUR_LAYERS && entry.mesh.fur() > 0; layer++) {
				draws.add(new Draw(entry.mesh, entry.mesh.solid(), entry.mesh.fur(), false));
				transforms.add(transform(entry, (float) layer / FUR_LAYERS));
			}
		}
		for (Entry entry : entries) {
			if (entry.mesh.glass() > 0) {
				draws.add(new Draw(entry.mesh, entry.mesh.solid() + entry.mesh.fur(), entry.mesh.glass(), true));
				transforms.add(transform(entry, 0));
			}
		}
		GpuBufferSlice[] uniforms = RenderSystem.getDynamicUniforms().writeTransforms(transforms.toArray(DynamicUniforms.Transform[]::new));
		try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder()
				.createRenderPass(() -> "NOVA models", target.getColorTextureView(), OptionalInt.empty(), target.getDepthTextureView(), OptionalDouble.empty())) {
			pass.setPipeline(FxPipelines.MODEL);
			RenderSystem.bindDefaultUniforms(pass);
			boolean glass = false;
			Model3d.Mesh bound = null;
			for (int i = 0; i < uniforms.length; i++) {
				Draw draw = draws.get(i);
				if (draw.glass && !glass) {
					glass = true;
					pass.setPipeline(FxPipelines.MODEL_GLASS);
				}
				if (draw.mesh != bound) {
					bound = draw.mesh;
					pass.setVertexBuffer(0, bound.vertices());
					pass.setIndexBuffer(bound.indices(), VertexFormat.IndexType.SHORT);
				}
				pass.setUniform("DynamicTransforms", uniforms[i]);
				pass.drawIndexed(0, draw.first, draw.count, 1);
			}
		}
	}

	private static DynamicUniforms.Transform transform(Entry entry, float layer) {
		Matrix4f view = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(entry.place);
		// The shader only needs the turning part; the free column says which layer of fur it is.
		Matrix4f turn = new Matrix4f(entry.place).setTranslation(layer, 0, 0);
		return new DynamicUniforms.Transform(view, entry.color, entry.look, turn);
	}
}
