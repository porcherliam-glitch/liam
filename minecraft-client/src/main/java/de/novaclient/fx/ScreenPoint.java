package de.novaclient.fx;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector4f;

/** Finds places of the world on the screen. */
public final class ScreenPoint {
	private ScreenPoint() {
	}

	/** x and y in real pixels and the distance in front of the eye, or null for places behind you. */
	public static float[] of(Vec3 place) {
		Minecraft client = Minecraft.getInstance();
		Vec3 camera = client.gameRenderer.getMainCamera().position();
		Vector4f point = new Vector4f((float) (place.x - camera.x), (float) (place.y - camera.y), (float) (place.z - camera.z), 1);
		SkyPainter.toScreen().transform(point);
		if (point.w <= 0.05F) {
			return null;
		}
		Window window = client.getWindow();
		return new float[] {(point.x / point.w * 0.5F + 0.5F) * window.getWidth(), (0.5F - point.y / point.w * 0.5F) * window.getHeight(), point.w};
	}
}
