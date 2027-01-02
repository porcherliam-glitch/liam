package de.novaclient.ui;

import java.util.List;

/** Finds room for displays that would cover each other. */
public final class HudRoom {
	private HudRoom() {
	}

	/**
	 * How far a display has to go up or down until it covers none of the others.
	 *
	 * @param taken places that are in use: x, y, width, height
	 * @param down the way to go first, away from the edge it belongs to
	 */
	public static float shift(List<float[]> taken, float x, float y, float width, float height, float screenHeight, float gap, boolean down) {
		for (boolean way : new boolean[] {down, !down}) {
			float at = y;
			for (int round = 0; round < 24; round++) {
				float[] other = hit(taken, x, at, width, height);
				if (other == null) {
					if (at >= 0 && at + height <= screenHeight) {
						return at - y;
					}
					break;
				}
				at = way ? other[1] + other[3] + gap : other[1] - height - gap;
			}
		}
		return 0;
	}

	private static float[] hit(List<float[]> taken, float x, float y, float width, float height) {
		for (float[] other : taken) {
			if (x + 1 < other[0] + other[2] && x + width > other[0] + 1 && y + 1 < other[1] + other[3] && y + height > other[1] + 1) {
				return other;
			}
		}
		return null;
	}
}
