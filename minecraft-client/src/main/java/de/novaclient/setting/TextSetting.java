package de.novaclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** A line of text. */
public final class TextSetting extends Setting<String> {
	private final String hint;

	public TextSetting(String id, String name, String value, String hint) {
		super(id, name, value);
		this.hint = hint;
	}

	/** Shown while the field is empty. */
	public String hint() {
		return hint;
	}

	public void set(String newValue) {
		value = newValue;
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(value);
	}

	@Override
	public void fromJson(JsonElement json) {
		value = json.getAsString();
	}
}
