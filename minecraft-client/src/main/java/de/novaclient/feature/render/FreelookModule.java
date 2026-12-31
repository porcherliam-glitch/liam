package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Look around your character while the key is held, without turning it. */
public final class FreelookModule extends Module {
	private boolean looking;
	private float yaw;
	private float pitch;
	private CameraType previousView;

	public FreelookModule() {
		super("freelook", "Freelook", Category.RENDER, "Taste halten und umschauen, ohne deine Figur zu drehen.");
		defaults(true, GLFW.GLFW_KEY_LEFT_ALT);
	}

	@Override
	public boolean worksWhileHeld() {
		return true;
	}

	@Override
	public void alwaysTick(Minecraft client) {
		boolean wanted = isKeyHeld(client);
		if (wanted && !looking) {
			yaw = client.player.getYRot();
			pitch = client.player.getXRot();
			previousView = client.options.getCameraType();
			client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		} else if (!wanted && looking) {
			client.options.setCameraType(previousView);
		}
		looking = wanted;
	}

	public boolean looking() {
		return looking;
	}

	/** Mouse movement in the units of {@code Entity.turn}. */
	public void turn(double x, double y) {
		yaw += (float) x * 0.15F;
		pitch = Math.max(-90.0F, Math.min(90.0F, pitch + (float) y * 0.15F));
	}

	public float yaw() {
		return yaw;
	}

	public float pitch() {
		return pitch;
	}
}
