package de.novaclient.util;

import java.util.HashMap;
import java.util.Map;

import de.novaclient.module.Module;

/** Measures how much processor time every module needs, to find out what makes the game stutter. */
public final class CostMeter {
	/** Times of one module in milliseconds: smoothed per game tick and per picture, and the worst moments lately. */
	public static final class Cost {
		private double tick;
		private double frame;
		private double worstTick;
		private double worstFrame;
		private double frameNow;

		public double tick() {
			return tick;
		}

		public double frame() {
			return frame;
		}

		public double worstTick() {
			return worstTick;
		}

		public double worstFrame() {
			return worstFrame;
		}
	}

	private static final Map<Module, Cost> COSTS = new HashMap<>();

	private CostMeter() {
	}

	private static Cost of(Module module) {
		return COSTS.computeIfAbsent(module, key -> new Cost());
	}

	public static void tick(Module module, long nanos) {
		Cost cost = of(module);
		double millis = nanos / 1_000_000.0;
		cost.tick += (millis - cost.tick) * 0.1;
		cost.worstTick = Math.max(cost.worstTick * 0.995, millis);
	}

	/** One module may draw several times per picture. */
	public static void draw(Module module, long nanos) {
		of(module).frameNow += nanos / 1_000_000.0;
	}

	public static void endFrame() {
		for (Cost cost : COSTS.values()) {
			cost.frame += (cost.frameNow - cost.frame) * 0.05;
			cost.worstFrame = Math.max(cost.worstFrame * 0.999, cost.frameNow);
			cost.frameNow = 0;
		}
	}

	public static Map<Module, Cost> costs() {
		return COSTS;
	}

	public static void reset() {
		COSTS.clear();
	}
}
