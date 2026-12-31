package de.liamclient.visual;

import de.liamclient.module.Category;
import de.liamclient.module.Module;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Look around your character while the key is held, without turning it. */
public final class FreelookModule extends Module {
	private KeyMapping holdKey;
	private boolean looking;
	private float yaw;
	private float pitch;
	private CameraType previousView;

	public FreelookModule() {
		super("freelook", "Freelook", Category.VISUAL, "Umschauen ohne zu drehen (linke Alt-Taste halten).");
	}

	@Override
	public boolean listed() {
		return false;
	}

	public void bind(KeyMapping key) {
		holdKey = key;
	}

	@Override
	public void alwaysTick(Minecraft client) {
		boolean wanted = isEnabled() && client.player != null && client.screen == null && holdKey.isDown();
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
