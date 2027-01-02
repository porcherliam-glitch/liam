package de.novaclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import de.novaclient.ui.render.Colors;

/** An ARGB color. */
public final class ColorSetting extends Setting<Integer> {
	private final boolean transparency;

	public ColorSetting(String id, String name, int value, boolean transparency) {
		super(id, name, value);
		this.transparency = transparency;
	}

	public int argb() {
		return value;
	}

	/** Whether the color may be see-through. */
	public boolean transparency() {
		return transparency;
	}

	public void set(int argb) {
		value = transparency ? argb : 0xFF000000 | argb;
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(String.format("#%08X", value));
	}

	@Override
	public void fromJson(JsonElement json) {
		Integer color = Colors.parseHex(json.getAsString());
		if (color != null) {
			set(color);
		}
	}
}
