package de.novaclient.fx;

import java.nio.ByteBuffer;
import java.util.Arrays;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.DynamicUniformStorage;
import org.joml.Matrix4fc;

/** The 16 vectors every effect shader gets as {@code NovaFx}. Fill them in order, then {@link #upload()}. */
final class FxUniforms {
	private static final int FLOATS = 64;

	/** A copy, because the storage compares with the block written before. */
	private record Block(float[] values) implements DynamicUniformStorage.DynamicUniform {
		@Override
		public void write(ByteBuffer buffer) {
			for (float value : values) {
				buffer.putFloat(value);
			}
		}

		@Override
		public boolean equals(Object other) {
			return other instanceof Block block && Arrays.equals(values, block.values);
		}

		@Override
		public int hashCode() {
			return Arrays.hashCode(values);
		}
	}

	private static DynamicUniformStorage<Block> storage;

	private final float[] values = new float[FLOATS];
	private int next;

	FxUniforms vec4(float x, float y, float z, float w) {
		values[next++] = x;
		values[next++] = y;
		values[next++] = z;
		values[next++] = w;
		return this;
	}

	FxUniforms color(int argb, float w) {
		return vec4((argb >> 16 & 0xFF) / 255F, (argb >> 8 & 0xFF) / 255F, (argb & 0xFF) / 255F, w);
	}

	FxUniforms matrix(Matrix4fc matrix) {
		matrix.get(values, next);
		next += 16;
		return this;
	}

	GpuBufferSlice upload() {
		if (storage == null) {
			storage = new DynamicUniformStorage<>("NOVA effects", FLOATS * Float.BYTES, 32);
		}
		return storage.writeUniform(new Block(values));
	}

	static void endFrame() {
		if (storage != null) {
			storage.endFrame();
		}
	}
}
