package de.novaclient.ui.hudeditor;

import java.util.List;

/** Finds the best nearby line for a dragged box: screen edges, screen center, other boxes or the grid. */
final class Snapper {
	static final float GRID = 16;
	static final float MARGIN = 8;
	private static final float REACH = 6;

	/** New position and the guide line to show (or NaN). */
	record Result(float position, float guide) {
	}

	private Snapper() {
	}

	/**
	 * Works for one axis.
	 *
	 * @param others start and size of the other boxes on this axis
	 */
	static Result snap(float position, float size, float screen, List<float[]> others, boolean guides, boolean grid) {
		float best = REACH;
		float result = position;
		float guide = Float.NaN;
		if (guides) {
			float[][] candidates = new float[3 + others.size() * 3][];
			candidates[0] = new float[] {MARGIN, 0};
			candidates[1] = new float[] {screen / 2, 0.5F};
			candidates[2] = new float[] {screen - MARGIN, 1};
			int index = 3;
			for (float[] other : others) {
				candidates[index++] = new float[] {other[0], 0};
				candidates[index++] = new float[] {other[0] + other[1] / 2, 0.5F};
				candidates[index++] = new float[] {other[0] + other[1], 1};
			}
			for (float[] candidate : candidates) {
				// Compare the line with the same edge of the box, and edges also with the opposite one.
				float[] anchors = candidate[1] == 0.5F ? new float[] {0.5F} : new float[] {candidate[1], 1 - candidate[1]};
				for (float anchor : anchors) {
					float distance = Math.abs(position + size * anchor - candidate[0]);
					if (distance < best) {
						best = distance;
						result = candidate[0] - size * anchor;
						guide = candidate[0];
					}
				}
			}
		}
		if (Float.isNaN(guide) && grid) {
			result = Math.round(position / GRID) * GRID;
		}
		return new Result(result, guide);
	}
}
