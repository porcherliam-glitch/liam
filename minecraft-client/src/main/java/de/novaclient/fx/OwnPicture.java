package de.novaclient.fx;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.UnaryOperator;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import de.novaclient.NovaClient;
import de.novaclient.ui.component.Toasts;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/** A picture the user puts into the folder config/novaclient. It is loaded again when the file changes. */
public final class OwnPicture {
	private final String file;
	private final Identifier id;
	private final UnaryOperator<NativeImage> change;
	private long changed = -1;
	private long nextLook;
	private boolean ready;

	/** @param change turns the picture into the layout the game needs; takes care of the old one */
	public OwnPicture(String file, UnaryOperator<NativeImage> change) {
		this.file = file;
		this.change = change;
		id = NovaClient.id("own_" + file.replace(".png", ""));
	}

	private Path path() {
		return Minecraft.getInstance().gameDirectory.toPath().resolve("config/novaclient").resolve(file);
	}

	/** Opens the folder in the file browser. */
	public void openFolder() {
		try {
			Files.createDirectories(path().getParent());
		} catch (IOException exception) {
			NovaClient.LOGGER.warn("Could not create the folder", exception);
		}
		Util.getPlatform().openPath(path().getParent());
	}

	/** The picture, or null as long as there is none. Looks for a new file every two seconds. */
	public Identifier texture() {
		long now = System.currentTimeMillis();
		if (now < nextLook || !RenderSystem.isOnRenderThread()) {
			return ready ? id : null;
		}
		nextLook = now + 2000;
		try {
			if (!Files.exists(path())) {
				ready = false;
				changed = -1;
				return null;
			}
			long time = Files.getLastModifiedTime(path()).toMillis();
			if (time != changed) {
				changed = time;
				try (InputStream stream = Files.newInputStream(path())) {
					NativeImage image = change.apply(NativeImage.read(stream));
					Minecraft.getInstance().getTextureManager().register(id, new SharpTexture("NOVA " + file, SharpTexture.levels(image, 5)));
					ready = true;
					Toasts.success("Eigenes Bild", file + " ist geladen");
				}
			}
		} catch (IOException | RuntimeException exception) {
			ready = false;
			NovaClient.LOGGER.warn("Could not read {}", file, exception);
			Toasts.error("Eigenes Bild", file + " ist kein PNG-Bild, das ich lesen kann");
		}
		return ready ? id : null;
	}

	/** A piece of a picture in another size, with soft edges. */
	public static void paint(NativeImage from, float fx, float fy, float fw, float fh, NativeImage to, int tx, int ty, int tw, int th) {
		for (int y = 0; y < th; y++) {
			for (int x = 0; x < tw; x++) {
				// The middle of several points, so that large pictures do not flicker when they get smaller
				int a = 0;
				int r = 0;
				int g = 0;
				int b = 0;
				for (int i = 0; i < 9; i++) {
					float sx = fx + (x + (i % 3 + 0.5F) / 3) / tw * fw;
					float sy = fy + (y + (i / 3 + 0.5F) / 3) / th * fh;
					int color = from.getPixel(Mth.clamp((int) sx, 0, from.getWidth() - 1), Mth.clamp((int) sy, 0, from.getHeight() - 1));
					a += color >>> 24;
					r += color >> 16 & 255;
					g += color >> 8 & 255;
					b += color & 255;
				}
				to.setPixel(tx + x, ty + y, a / 9 << 24 | r / 9 << 16 | g / 9 << 8 | b / 9);
			}
		}
	}
}
