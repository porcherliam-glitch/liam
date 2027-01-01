package de.novaclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;

/** Not a value but a button in the settings of a module. Nothing of it is saved. */
public final class ActionSetting extends Setting<Boolean> {
	private final Runnable action;

	public ActionSetting(String id, String name, Runnable action) {
		super(id, name, false);
		this.action = action;
	}

	public void run() {
		action.run();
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
