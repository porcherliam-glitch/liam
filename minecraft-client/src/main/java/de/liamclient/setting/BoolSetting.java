package de.liamclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class BoolSetting extends Setting<Boolean> {
	public BoolSetting(String id, String name, boolean value) {
		super(id, name, value);
	}

	public boolean on() {
		return value;
	}

	public void set(boolean newValue) {
		value = newValue;
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(value);
	}

	@Override
	public void fromJson(JsonElement json) {
		set(json.getAsBoolean());
	}
}
