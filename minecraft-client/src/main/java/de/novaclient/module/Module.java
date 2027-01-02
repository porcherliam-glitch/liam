package de.novaclient.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import de.novaclient.setting.ActionSetting;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.HeadingSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.RangeSetting;
import de.novaclient.setting.Setting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.input.KeyState;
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
	private List<String> otherNames = List.of();
	private boolean favorite;
	private int key = NO_KEY;
	private boolean enabledByDefault;
	private int defaultKey = NO_KEY;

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

	// Settings

	public final List<Setting<?>> settings() {
		return Collections.unmodifiableList(settings);
	}

	protected final BoolSetting bool(String settingId, String title, boolean value) {
		return register(new BoolSetting(settingId, title, value));
	}

	protected final NumberSetting number(String settingId, String title, double value, double min, double max, double step) {
		return register(new NumberSetting(settingId, title, value, min, max, step));
	}

	/** Two numbers; the module takes a random one between them each time. */
	protected final RangeSetting range(String settingId, String title, double low, double high, double min, double max, double step) {
		return register(new RangeSetting(settingId, title, low, high, min, max, step));
	}

	protected final ModeSetting mode(String settingId, String title, String... options) {
		return register(new ModeSetting(settingId, title, options));
	}

	protected final ColorSetting color(String settingId, String title, int value, boolean transparency) {
		return register(new ColorSetting(settingId, title, value, transparency));
	}

	protected final TextSetting text(String settingId, String title, String value, String hint) {
		return register(new TextSetting(settingId, title, value, hint));
	}

	/** A title above the following settings. */
	protected final void heading(String title) {
		register(new HeadingSetting("heading_" + settings.size(), title));
	}

	/** A button in the settings. */
	protected final ActionSetting action(String settingId, String title, Runnable action) {
		return register(new ActionSetting(settingId, title, action));
	}

	/** A color that follows the theme until the user picks another one. */
	protected final ThemedColor themedColor() {
		return new ThemedColor(bool("theme_color", "Farbe vom Theme", true), color("color", "Eigene Farbe", 0xFFFFFFFF, false));
	}

	private <T extends Setting<?>> T register(T setting) {
		settings.add(setting);
		return setting;
	}

	/** Called in the constructor of modules that are on or have a key from the start. */
	protected final void defaults(boolean on, int startKey) {
		enabledByDefault = on;
		defaultKey = startKey;
		key = startKey;
	}

	/** True if a setting or the key differs from the default. */
	public final boolean isModified() {
		return key != defaultKey || settings.stream().anyMatch(Setting::isModified);
	}

	public final boolean isKeyModified() {
		return key != defaultKey;
	}

	public final void resetKey() {
		key = defaultKey;
	}

	/** Settings and key back to default; stays on or off. */
	public final void resetSettings() {
		settings.forEach(Setting::reset);
		key = defaultKey;
	}

	/** Everything back to how it was on the very first start. */
	public void restoreDefaults() {
		resetSettings();
		favorite = false;
		setEnabled(enabledByDefault);
	}

	// State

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

	/** Other names people know this module by. The search finds them too. */
	public final Module also(String... names) {
		otherNames = List.of(names);
		return this;
	}

	public final List<String> otherNames() {
		return otherNames;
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

	/** True for modules that work while their key is held, instead of being switched by it. */
	public boolean worksWhileHeld() {
		return false;
	}

	/** True while enabled and the key is held down during the game. */
	protected final boolean isKeyHeld(Minecraft client) {
		return enabled && client.screen == null && client.player != null && KeyState.isDown(key);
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
