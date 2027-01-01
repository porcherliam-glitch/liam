package de.novaclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;

/** A title between settings. Nothing of it is saved. */
public final class HeadingSetting extends Setting<Boolean> {
	public HeadingSetting(String id, String name) {
		super(id, name, false);
	}

	@Override
	public boolean isStored() {
		return false;
	}

	@Override
	public JsonElement toJson() {
		return JsonNull.INSTANCE;
	}

	@Override
	public void fromJson(JsonElement json) {
		// Nothing to read
	}
}
