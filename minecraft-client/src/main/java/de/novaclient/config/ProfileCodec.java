package de.novaclient.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.module.HudModule;
import de.novaclient.module.Module;
import de.novaclient.setting.Setting;

/** Turns the state of all modules into JSON and back. */
final class ProfileCodec {
	private ProfileCodec() {
	}

	static JsonObject write() {
		JsonObject modules = new JsonObject();
		for (Module module : Modules.all()) {
			JsonObject entry = new JsonObject();
			entry.addProperty("enabled", module.isEnabled());
			entry.addProperty("key", module.key());
			entry.addProperty("favorite", module.isFavorite());
			if (module instanceof HudModule hud) {
				entry.addProperty("x", hud.relativeX());
				entry.addProperty("y", hud.relativeY());
			}
			entry.add("settings", writeSettings(module));
			modules.add(module.id(), entry);
		}
		JsonObject root = new JsonObject();
		root.addProperty("client", "NOVA");
		root.add("modules", modules);
		return root;
	}

	/** Applies a profile. Modules missing in the file get their default values. */
	static void apply(JsonObject root) {
		JsonObject modules = object(root, "modules");
		for (Module module : Modules.all()) {
			JsonObject entry = object(modules, module.id());
			module.restoreDefaults();
			if (entry.size() == 0) {
				continue;
			}
			try {
				read(module, entry);
			} catch (RuntimeException exception) {
				// One damaged entry must not cost the others.
				NovaClient.LOGGER.warn("Ignoring damaged settings of {}", module.id(), exception);
			}
		}
	}

	private static void read(Module module, JsonObject entry) {
		readSettings(module, object(entry, "settings"));
		if (entry.has("key")) {
			module.setKey(entry.get("key").getAsInt());
		}
		if (entry.has("favorite")) {
			module.setFavorite(entry.get("favorite").getAsBoolean());
		}
		if (module instanceof HudModule hud && entry.has("x") && entry.has("y")) {
			hud.setRelativePosition(entry.get("x").getAsDouble(), entry.get("y").getAsDouble());
		}
		// Last, so that onEnable already sees the settings.
		if (entry.has("enabled") && module.remembersState()) {
			module.setEnabled(entry.get("enabled").getAsBoolean());
		}
	}

	static JsonObject writeSettings(Module module) {
		JsonObject settings = new JsonObject();
		for (Setting<?> setting : module.settings()) {
			if (setting.isStored()) {
				settings.add(setting.id(), setting.toJson());
			}
		}
		return settings;
	}

	static void readSettings(Module module, JsonObject settings) {
		for (Setting<?> setting : module.settings()) {
			if (settings.has(setting.id())) {
				try {
					setting.fromJson(settings.get(setting.id()));
				} catch (RuntimeException exception) {
					// A value from another version: only this one goes back to normal.
					setting.reset();
					NovaClient.LOGGER.warn("Ignoring the value {} of {}", setting.id(), module.id());
				}
			}
		}
	}

	static JsonObject object(JsonObject parent, String name) {
		JsonElement element = parent.get(name);
		return element != null && element.isJsonObject() ? element.getAsJsonObject() : new JsonObject();
	}
}
