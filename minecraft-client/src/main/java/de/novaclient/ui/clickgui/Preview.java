package de.novaclient.ui.clickgui;

import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/** Looks at your own figure from outside while you change how it looks. */
public final class Preview {
	private static boolean on;
	private static boolean touched;
	private static float yaw;
	private static float pitch;
	private static float distance = 3.6F;
	private static final Anim ZOOM = new Anim(3.6F);
	private static CameraType before = CameraType.FIRST_PERSON;
	private static boolean hidden;

	private Preview() {
	}

	public static boolean isOn() {
		return on;
	}

	static void start(Minecraft client) {
		if (on || client.player == null) {
			return;
		}
		on = true;
		touched = false;
		before = client.options.getCameraType();
		client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		hidden = client.options.hideGui;
		client.options.hideGui = true;
		yaw = client.player.getYRot() + 180 - 24;
		pitch = 10;
	}

	static void stop(Minecraft client) {
		if (on) {
			on = false;
			client.options.setCameraType(before);
			client.options.hideGui = hidden;
		}
	}

	static void turn(float x, float y) {
		touched = true;
		yaw += x * 0.45F;
		pitch = Mth.clamp(pitch + y * 0.35F, -60, 85);
	}

	static void zoom(double amount) {
		distance = Mth.clamp(distance - (float) amount * 0.5F, 1.6F, 12);
	}

	/** Called once for every picture. It turns by itself until you take over. */
	public static void frame() {
		ZOOM.glide(distance, Anim.FAST);
		if (!touched && AnimationManager.enabled()) {
			yaw += AnimationManager.delta() * 9;
		}
	}

	public static float yaw() {
		return yaw;
	}

	public static float pitch() {
		return pitch;
	}

	public static float distance() {
		return ZOOM.get();
	}
}
