package de.novaclient.setting;

import java.util.Locale;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class NumberSetting extends Setting<Double> {
	private final double min;
	private final double max;
	private final double step;

	public NumberSetting(String id, String name, double value, double min, double max, double step) {
		super(id, name, value);
		this.min = min;
		this.max = max;
		this.step = step;
	}

	public double min() {
		return min;
	}

	public double max() {
		return max;
	}

	public double step() {
		return step;
	}

	public float asFloat() {
		return value.floatValue();
	}

	public int asInt() {
		return (int) Math.round(value);
	}

	/** Snaps to the step and keeps the value inside the allowed range. */
	public void set(double newValue) {
		if (Double.isNaN(newValue)) {
			return;
		}
		double snapped = min + Math.round((newValue - min) / step) * step;
		value = Math.max(min, Math.min(max, snapped));
	}

	/** Position of the slider knob from 0 to 1. */
	public double fraction() {
		return (value - min) / (max - min);
	}

	public void setFraction(double fraction) {
		set(min + fraction * (max - min));
	}

	public String display() {
		if (step >= 1) {
			return String.valueOf(asInt());
		}
		return String.format(Locale.ROOT, step >= 0.1 ? "%.1f" : "%.2f", value);
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(value);
	}

	@Override
	public void fromJson(JsonElement json) {
		set(json.getAsDouble());
	}
}
