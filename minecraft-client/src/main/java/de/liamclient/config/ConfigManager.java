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
import de.liamclient.module.HudModule;
import de.liamclient.module.Module;
import de.liamclient.module.ModuleManager;

/** Stores which modules are on and where the HUD boxes are (config/liamclient.json). */
public final class ConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final Path file;

	public ConfigManager(Path file) {
		this.file = file;
	}

	public void load(ModuleManager modules) {
		if (!Files.exists(file)) {
			return;
		}
		try {
			JsonObject root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
			for (Module module : modules.all()) {
				JsonElement element = root.get(module.id());
				if (element == null || !element.isJsonObject()) {
					continue;
				}
				JsonObject entry = element.getAsJsonObject();
				if (entry.has("enabled")) {
					module.setEnabled(entry.get("enabled").getAsBoolean());
				}
				if (module instanceof HudModule hud && entry.has("x") && entry.has("y")) {
					hud.setRelativePosition(entry.get("x").getAsDouble(), entry.get("y").getAsDouble());
				}
			}
		} catch (IOException | RuntimeException exception) {
			// A broken file must never stop the game from starting.
			LiamClient.LOGGER.warn("Could not read {}, using default settings", file, exception);
		}
	}

	public void save(ModuleManager modules) {
		JsonObject root = new JsonObject();
		for (Module module : modules.all()) {
			JsonObject entry = new JsonObject();
			entry.addProperty("enabled", module.isEnabled());
			if (module instanceof HudModule hud) {
				entry.addProperty("x", hud.relativeX());
				entry.addProperty("y", hud.relativeY());
			}
			root.add(module.id(), entry);
		}
		try {
			Files.createDirectories(file.getParent());
			Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
			Files.writeString(temporary, GSON.toJson(root), StandardCharsets.UTF_8);
			Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException exception) {
			LiamClient.LOGGER.warn("Could not save {}", file, exception);
		}
	}
}
