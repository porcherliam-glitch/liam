package de.novaclient.ui.anim;

import de.novaclient.config.ClientSettings;

/** The common clock of all animations. */
public final class AnimationManager {
	private static long lastFrame;
	private static long frame;
	private static float delta;
	private static float time;

	private AnimationManager() {
	}

	/** Called once at the start of every frame. */
	public static void nextFrame() {
		long now = System.nanoTime();
		// After a pause or a hang continue softly instead of jumping.
		delta = lastFrame == 0 ? 0 : Math.min(0.05F, (now - lastFrame) / 1_000_000_000F);
		lastFrame = now;
		time += delta;
		frame++;
	}

	public static long frame() {
		return frame;
	}

	public static float delta() {
		return delta;
	}

	/** Seconds, for endless animations. */
	public static float time() {
		return time;
	}

	public static boolean enabled() {
		return ClientSettings.INSTANCE.animations();
	}

	public static float speed() {
		return ClientSettings.INSTANCE.animationSpeed();
	}
}
