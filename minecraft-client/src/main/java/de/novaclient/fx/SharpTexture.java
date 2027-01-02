package de.novaclient.fx;

import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.TextureFormat;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.lwjgl.system.MemoryUtil;

/** A picture with smaller copies of itself, so that it neither flickers from far away nor looks blocky up close. */
public final class SharpTexture extends AbstractTexture {
	/** Only on the render thread. Frees the pictures. */
	public SharpTexture(String label, List<NativeImage> levels) {
		NativeImage first = levels.getFirst();
		GpuDevice device = RenderSystem.getDevice();
		texture = device.createTexture(label, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, TextureFormat.RGBA8, first.getWidth(), first.getHeight(), 1, levels.size());
		textureView = device.createTextureView(texture);
		sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR, true);
		for (int level = 0; level < levels.size(); level++) {
			NativeImage image = levels.get(level);
			device.createCommandEncoder().writeToTexture(texture, image, level, 0, 0, 0, image.getWidth(), image.getHeight(), 0, 0);
			image.close();
		}
	}

	/** The picture itself and copies that are half as large each time. May run on any thread. */
	public static List<NativeImage> levels(NativeImage image, int count) {
		List<NativeImage> levels = new ArrayList<>();
		levels.add(image);
		while (levels.size() < count && image.getWidth() > 1 && image.getHeight() > 1) {
			image = half(image);
			levels.add(image);
		}
		return levels;
	}

	private static NativeImage half(NativeImage image) {
		int width = image.getWidth() / 2;
		int height = image.getHeight() / 2;
		NativeImage small = new NativeImage(width, height, false);
		IntBuffer from = MemoryUtil.memIntBuffer(image.getPointer(), image.getWidth() * image.getHeight());
		IntBuffer to = MemoryUtil.memIntBuffer(small.getPointer(), width * height);
		int line = image.getWidth();
		for (int y = 0; y < height; y++) {
			int row = y * 2 * line;
			for (int x = 0; x < width; x++) {
				int at = row + x * 2;
				int a = from.get(at);
				int b = from.get(at + 1);
				int c = from.get(at + line);
				int d = from.get(at + line + 1);
				// Two channels at once: every second byte has room for the sum.
				int low = (a & 0xFF00FF) + (b & 0xFF00FF) + (c & 0xFF00FF) + (d & 0xFF00FF) + 0x020002;
				int high = (a >>> 8 & 0xFF00FF) + (b >>> 8 & 0xFF00FF) + (c >>> 8 & 0xFF00FF) + (d >>> 8 & 0xFF00FF) + 0x020002;
				to.put(y * width + x, low >>> 2 & 0xFF00FF | (high >>> 2 & 0xFF00FF) << 8);
			}
		}
		return small;
	}
}
