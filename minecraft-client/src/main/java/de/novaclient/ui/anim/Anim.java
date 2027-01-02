package de.novaclient.ui.anim;

/** A value that glides to its target, equally fast at any frame rate. */
public final class Anim {
	public static final float FAST = 22;
	public static final float NORMAL = 15;
	public static final float SLOW = 9;

	private float value;

	public Anim(float value) {
		this.value = value;
	}

	public float get() {
		return value;
	}

	public void set(float newValue) {
		value = newValue;
	}

	/** Moves towards the target; call once per frame. */
	public float to(float target, float speed) {
		if (!AnimationManager.enabled()) {
			value = target;
			return value;
		}
		value += (target - value) * (1 - (float) Math.exp(-speed * AnimationManager.speed() * AnimationManager.delta()));
		if (Math.abs(target - value) < 0.0015F) {
			value = target;
		}
		return value;
	}

	public float to(boolean on, float speed) {
		return to(on ? 1 : 0, speed);
	}

	/** Like {@link #to}, but for positions, where a fraction of a unit cannot be seen. */
	public float glide(float target, float speed) {
		to(target, speed);
		if (Math.abs(target - value) < 0.2F) {
			value = target;
		}
		return value;
	}

	/** Starts fast and ends softly; for progress values from 0 to 1. */
	public static float easeOut(float progress) {
		float rest = 1 - Math.max(0, Math.min(1, progress));
		return 1 - rest * rest * rest;
	}
}
