package de.novaclient.fx;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.textures.GpuTextureView;
import de.novaclient.NovaClient;
import de.novaclient.ui.anim.AnimationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** Loads the large pictures of the sky in the background; only the one in use stays in memory. */
public final class SkyPictures {
	private static final Map<SkyStyle, CompletableFuture<List<NativeImage>>> LOADING = new EnumMap<>(SkyStyle.class);
	private static final Map<SkyStyle, SharpTexture> READY = new EnumMap<>(SkyStyle.class);
	private static final Map<SkyStyle, Float> USED = new EnumMap<>(SkyStyle.class);

	private SkyPictures() {
	}

	public static boolean isReady(SkyStyle style) {
		return READY.containsKey(style);
	}

	/** The picture, or null while it is still on its way. */
	static GpuTextureView get(SkyStyle style) {
		float now = AnimationManager.time();
		USED.put(style, now);
		SharpTexture texture = READY.get(style);
		if (texture == null) {
			CompletableFuture<List<NativeImage>> loading = LOADING.computeIfAbsent(style, key -> CompletableFuture.supplyAsync(() -> SharpTexture.levels(read(key), 5), Util.backgroundExecutor()));
			if (!loading.isDone()) {
				return null;
			}
			LOADING.remove(style);
			// A broken file ends here and switches the module off, see Fx.
			texture = new SharpTexture("NOVA sky " + style.picture(), loading.join());
			READY.put(style, texture);
		}
		// Others that nobody has seen for a while give their memory back.
		READY.entrySet().removeIf(entry -> {
			boolean old = now - USED.getOrDefault(entry.getKey(), 0F) > 8;
			if (old) {
				entry.getValue().close();
			}
			return old;
		});
		return texture.getTextureView();
	}

	private static NativeImage read(SkyStyle style) {
		ByteBuffer data = null;
		try (InputStream stream = Minecraft.getInstance().getResourceManager().open(NovaClient.id("textures/sky/" + style.picture() + ".jpg")); MemoryStack stack = MemoryStack.stackPush()) {
			data = TextureUtil.readResource(stream);
			data.rewind();
			IntBuffer width = stack.mallocInt(1);
			IntBuffer height = stack.mallocInt(1);
			ByteBuffer pixels = STBImage.stbi_load_from_memory(data, width, height, stack.mallocInt(1), 4);
			if (pixels == null) {
				throw new IOException("Could not read the picture: " + STBImage.stbi_failure_reason());
			}
			return new NativeImage(NativeImage.Format.RGBA, width.get(0), height.get(0), true, MemoryUtil.memAddress(pixels));
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		} finally {
			if (data != null) {
				MemoryUtil.memFree(data);
			}
		}
	}

	/** Starts to load a picture that is needed soon. */
	public static void prepare(SkyStyle style) {
		get(style);
	}
}
