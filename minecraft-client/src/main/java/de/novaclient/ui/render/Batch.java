package de.novaclient.ui.render;

import java.util.Arrays;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;

/** Collected rectangles, handed to the game as one single element. The arrays are reused every frame. */
final class Batch implements GuiElementRenderState {
	private static final int FLOATS = 5;
	private static final int INTS = 3;

	private float[] floats = new float[4 * FLOATS * 256];
	private int[] ints = new int[4 * INTS * 256];
	private int vertices;
	private float minX;
	private float minY;
	private float maxX;
	private float maxY;
	private ScreenRectangle bounds;
	private ScreenRectangle scissor;

	void reset(ScreenRectangle area) {
		vertices = 0;
		scissor = area;
		minX = minY = Float.MAX_VALUE;
		maxX = maxY = -Float.MAX_VALUE;
	}

	boolean isEmpty() {
		return vertices == 0;
	}

	int quads() {
		return vertices / 4;
	}

	void vertex(float x, float y, float u, float v, int color, int size, int shape, float softness) {
		int f = vertices * FLOATS;
		int i = vertices * INTS;
		if (f + FLOATS > floats.length) {
			floats = Arrays.copyOf(floats, floats.length * 2);
			ints = Arrays.copyOf(ints, ints.length * 2);
		}
		floats[f] = x;
		floats[f + 1] = y;
		floats[f + 2] = u;
		floats[f + 3] = v;
		floats[f + 4] = softness;
		ints[i] = color;
		ints[i + 1] = size;
		ints[i + 2] = shape;
		vertices++;
		minX = Math.min(minX, x);
		minY = Math.min(minY, y);
		maxX = Math.max(maxX, x);
		maxY = Math.max(maxY, y);
	}

	void finish() {
		int left = (int) Math.floor(minX);
		int top = (int) Math.floor(minY);
		bounds = new ScreenRectangle(left, top, (int) Math.ceil(maxX) - left, (int) Math.ceil(maxY) - top);
		if (scissor != null) {
			bounds = scissor.intersection(bounds);
		}
	}

	@Override
	public void buildVertices(VertexConsumer consumer) {
		for (int vertex = 0; vertex < vertices; vertex++) {
			int f = vertex * FLOATS;
			int i = vertex * INTS;
			consumer.addVertex(floats[f], floats[f + 1], 0)
					.setColor(ints[i])
					.setUv(floats[f + 2], floats[f + 3])
					.setUv1((short) (ints[i + 1] >> 16), (short) ints[i + 1])
					.setUv2((short) (ints[i + 2] >> 16), (short) ints[i + 2])
					.setLineWidth(floats[f + 4]);
		}
	}

	@Override
	public RenderPipeline pipeline() {
		return UiPipeline.UI;
	}

	@Override
	public TextureSetup textureSetup() {
		return Atlas.texture();
	}

	@Override
	public ScreenRectangle scissorArea() {
		return scissor;
	}

	@Override
	public ScreenRectangle bounds() {
		return bounds;
	}
}
