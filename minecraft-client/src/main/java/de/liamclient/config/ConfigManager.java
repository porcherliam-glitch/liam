package de.liamclient.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.liamclient.LiamClient;
import de.liamclient.Modules;
import de.liamclient.misc.Friends;
import de.liamclient.module.HudModule;
import de.liamclient.module.Module;
import de.liamclient.setting.Setting;

/** Stores modules, keys, settings, HUD positions and friends (config/liamclient.json). */
public final class ConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final Path file;

	public ConfigManager(Path file) {
		this.file = file;
	}

	public void load() {
		if (!Files.exists(file)) {
			Modules.applyDefaults();
			return;
		}
		Modules.applyDefaults();
		try {
			JsonObject root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
			JsonObject modules = object(root, "modules");
			for (Module module : Modules.all()) {
				JsonObject entry = object(modules, module.id());
				if (entry.size() > 0) {
					read(module, entry);
				}
			}
			if (root.has("friends")) {
				root.getAsJsonArray("friends").forEach(name -> Friends.add(name.getAsString()));
			}
		} catch (IOException | RuntimeException exception) {
			// A broken file must never stop the game from starting.
			LiamClient.LOGGER.warn("Could not read {}, using default settings", file, exception);
		}
	}

	private static void read(Module module, JsonObject entry) {
		JsonObject settings = object(entry, "settings");
		for (Setting<?> setting : module.settings()) {
			if (settings.has(setting.id())) {
				setting.fromJson(settings.get(setting.id()));
			}
		}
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
		if (entry.has("enabled") && module.toggleable() && module.remembersState()) {
			module.setEnabled(entry.get("enabled").getAsBoolean());
		}
	}

	public void save() {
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
			JsonObject settings = new JsonObject();
			for (Setting<?> setting : module.settings()) {
				settings.add(setting.id(), setting.toJson());
			}
			entry.add("settings", settings);
			modules.add(module.id(), entry);
		}
		JsonObject root = new JsonObject();
		root.add("modules", modules);
		root.add("friends", GSON.toJsonTree(Friends.all()));
		try {
			Files.createDirectories(file.getParent());
			Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
			Files.writeString(temporary, GSON.toJson(root), StandardCharsets.UTF_8);
			Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException exception) {
			LiamClient.LOGGER.warn("Could not save {}", file, exception);
		}
	}

	private static JsonObject object(JsonObject parent, String name) {
		JsonElement element = parent.get(name);
		return element != null && element.isJsonObject() ? element.getAsJsonObject() : new JsonObject();
	}
}
