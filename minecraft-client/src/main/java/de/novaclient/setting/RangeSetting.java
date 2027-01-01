package de.novaclient.setting;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import de.novaclient.Modules;

/** Two numbers, from and to. Modules take a random value between them. */
public final class RangeSetting extends Setting<RangeSetting.Range> {
	public record Range(double low, double high) {
	}

	private final double min;
	private final double max;
	private final double step;

	public RangeSetting(String id, String name, double low, double high, double min, double max, double step) {
		super(id, name, new Range(low, high));
		this.min = min;
		this.max = max;
		this.step = step;
	}

	public double step() {
		return step;
	}

	public double low() {
		return value.low;
	}

	public double high() {
		return value.high;
	}

	/** Any number between the two. */
	public double random() {
		return value.high <= value.low ? value.low : ThreadLocalRandom.current().nextDouble(value.low, value.high);
	}

	public int randomInt() {
		return ThreadLocalRandom.current().nextInt((int) Math.round(value.low), (int) Math.round(value.high) + 1);
	}

	private double snap(double number) {
		return Double.isNaN(number) ? min : Math.max(min, Math.min(max, min + Math.round((number - min) / step) * step));
	}

	/** The smaller one always stays the smaller one. */
	public void set(double low, double high) {
		double first = snap(low);
		double second = snap(high);
		value = new Range(Math.min(first, second), Math.max(first, second));
	}

	public double fraction(boolean upper) {
		return ((upper ? value.high : value.low) - min) / (max - min);
	}

	public void setFraction(boolean upper, double fraction) {
		double number = snap(min + fraction * (max - min));
		if (upper) {
			value = new Range(value.low, Math.max(value.low, number));
		} else {
			value = new Range(Math.min(value.high, number), value.high);
		}
	}

	public String display() {
		String format = step >= 1 ? "%.0f" : step >= 0.1 ? "%.1f" : "%.2f";
		String low = String.format(Locale.ROOT, format, value.low);
		String high = String.format(Locale.ROOT, format, value.high);
		return low.equals(high) ? low : low + " – " + high;
	}

	@Override
	public JsonElement toJson() {
		JsonArray array = new JsonArray();
		array.add(value.low);
		array.add(value.high);
		return array;
	}

	@Override
	public void fromJson(JsonElement json) {
		if (json.isJsonPrimitive()) {
			// From a version in which this was a single number
			set(json.getAsDouble(), json.getAsDouble());
			return;
		}
		JsonArray array = json.getAsJsonArray();
		set(array.get(0).getAsDouble(), array.get(1).getAsDouble());
	}
}
