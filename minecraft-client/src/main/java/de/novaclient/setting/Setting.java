package de.novaclient.setting;

import java.util.function.BooleanSupplier;

import com.google.gson.JsonElement;

/** One adjustable value of a module, shown in the menu and saved to the profile. */
public abstract class Setting<T> {
	private final String id;
	private final String name;
	private final T defaultValue;
	protected T value;
	private BooleanSupplier shown = () -> true;

	protected Setting(String id, String name, T value) {
		this.id = id;
		this.name = name;
		this.value = value;
		this.defaultValue = value;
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

	/** Shows this setting only while the condition is true, so that the menu stays tidy. */
	public final Setting<T> showIf(BooleanSupplier condition) {
		shown = condition;
		return this;
	}

	public final boolean isShown() {
		return shown.getAsBoolean();
	}

	/** False for buttons and titles, which have no value. */
	public boolean isStored() {
		return true;
	}

	/** The value it has before anybody changes it. */
	public final T standard() {
		return defaultValue;
	}

	public final boolean isModified() {
		return !value.equals(defaultValue);
	}

	public final void reset() {
		value = defaultValue;
	}

	public abstract JsonElement toJson();

	public abstract void fromJson(JsonElement json);
}
