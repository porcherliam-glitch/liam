package de.liamclient.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import de.liamclient.setting.BoolSetting;
import de.liamclient.setting.ModeSetting;
import de.liamclient.setting.NumberSetting;
import de.liamclient.setting.Setting;
import net.minecraft.client.Minecraft;

/** A feature that can be switched on and off in the menu or with its own key. */
public abstract class Module {
	public static final int NO_KEY = -1;

	private final String id;
	private final String name;
	private final String description;
	private final Category category;
	private final List<Setting<?>> settings = new ArrayList<>();
	private boolean enabled;
	private boolean favorite;
	private int key = NO_KEY;

	protected Module(String id, String name, Category category, String description) {
		this.id = id;
		this.name = name;
		this.category = category;
		this.description = description;
	}

	public final String id() {
		return id;
	}

	public final String name() {
		return name;
	}

	public final String description() {
		return description;
	}

	public final Category category() {
		return category;
	}

	public final List<Setting<?>> settings() {
		return Collections.unmodifiableList(settings);
	}

	protected final BoolSetting bool(String settingId, String title, boolean value) {
		return register(new BoolSetting(settingId, title, value));
	}

	protected final NumberSetting number(String settingId, String title, double value, double min, double max, double step) {
		return register(new NumberSetting(settingId, title, value, min, max, step));
	}

	protected final ModeSetting mode(String settingId, String title, String... options) {
		return register(new ModeSetting(settingId, title, options));
	}

	private <T extends Setting<?>> T register(T setting) {
		settings.add(setting);
		return setting;
	}

	public final boolean isEnabled() {
		return enabled;
	}

	public final void setEnabled(boolean value) {
		if (enabled == value) {
			return;
		}
		enabled = value;
		if (value) {
			onEnable(Minecraft.getInstance());
		} else {
			onDisable(Minecraft.getInstance());
		}
	}

	public final void toggle() {
		setEnabled(!enabled);
	}

	public final boolean isFavorite() {
		return favorite;
	}

	public final void setFavorite(boolean value) {
		favorite = value;
	}

	public final int key() {
		return key;
	}

	public final void setKey(int value) {
		key = value;
	}

	/** False for entries that only hold settings. */
	public boolean toggleable() {
		return true;
	}

	/** False for modules that wait for a key and would only clutter the list of active modules. */
	public boolean listed() {
		return true;
	}

	/** False for modules that must always start switched off. */
	public boolean remembersState() {
		return true;
	}

	/** May run before a world is loaded: check for null. */
	protected void onEnable(Minecraft client) {
	}

	protected void onDisable(Minecraft client) {
	}

	/** Every tick while enabled and inside a world. */
	public void onTick(Minecraft client) {
	}

	/** Every tick, also while disabled or in a menu. */
	public void alwaysTick(Minecraft client) {
	}
}
