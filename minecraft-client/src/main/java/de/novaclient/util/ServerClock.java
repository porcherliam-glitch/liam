package de.novaclient.util;

import java.util.ArrayDeque;
import java.util.Deque;

import net.minecraft.util.Mth;

/** How fast the server really runs. It sends the time of day after every twenty of its own ticks. */
public final class ServerClock {
	private static final Deque<Float> SPEEDS = new ArrayDeque<>();
	private static long last;

	private ServerClock() {
	}

	/** Called by the mixin for every time the server sends. */
	public static void onTime() {
		long now = System.currentTimeMillis();
		if (last > 0 && now > last) {
			SPEEDS.addLast(Mth.clamp(20_000F / (now - last), 0, 20));
			while (SPEEDS.size() > 6) {
				SPEEDS.removeFirst();
			}
		}
		last = now;
	}

	public static void reset() {
		SPEEDS.clear();
		last = 0;
	}

	/** Ticks per second, 20 if all is well. */
	public static float tps() {
		if (SPEEDS.isEmpty()) {
			return 20;
		}
		float sum = 0;
		for (float speed : SPEEDS) {
			sum += speed;
		}
		// The way over the internet is never equally long; a little less than twenty is still full speed.
		float average = sum / SPEEDS.size();
		return average > 19.2F ? 20 : average;
	}

	/** Seconds without any sign of life. */
	public static float silence() {
		return last == 0 ? 0 : (System.currentTimeMillis() - last) / 1000F;
	}
}
