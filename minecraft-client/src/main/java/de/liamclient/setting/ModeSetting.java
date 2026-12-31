package de.liamclient.setting;

import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** One of several named options; the first one is the default. */
public final class ModeSetting extends Setting<String> {
	private final List<String> options;

	public ModeSetting(String id, String name, String... options) {
		super(id, name, options[0]);
		this.options = List.of(options);
	}

	public boolean is(String option) {
		return value.equals(option);
	}

	public int index() {
		return options.indexOf(value);
	}

	public void cycle(int direction) {
		value = options.get(Math.floorMod(index() + direction, options.size()));
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(value);
	}

	@Override
	public void fromJson(JsonElement json) {
		String option = json.getAsString();
		if (options.contains(option)) {
			value = option;
		}
	}
}
