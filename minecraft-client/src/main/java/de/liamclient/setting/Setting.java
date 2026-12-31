package de.liamclient.setting;

import com.google.gson.JsonElement;

/** One adjustable value of a module, shown in the menu and saved to the config. */
public abstract class Setting<T> {
	private final String id;
	private final String name;
	protected T value;

	protected Setting(String id, String name, T value) {
		this.id = id;
		this.name = name;
		this.value = value;
	}

	public final String id() {
		return id;
	}

	public final String name() {
		return name;
	}

	public final T get() {
		return value;
	}

	public abstract JsonElement toJson();

	public abstract void fromJson(JsonElement json);
}
