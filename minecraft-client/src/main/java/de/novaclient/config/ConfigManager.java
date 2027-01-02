package de.novaclient.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.feature.misc.Friends;
import de.novaclient.module.Module;

/**
 * Profiles on disk: {@code config/novaclient/profiles/<name>.json}. Look and friends are the same
 * for all profiles and live in {@code config/novaclient/client.json}.
 */
public final class ConfigManager {
	public static final String FIRST_PROFILE = "Standard";
	private static final int MAX_NAME = 24;
	private static final long SAVE_DELAY_MILLIS = 800;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final Path folder;
	private final Path oldFile;
	private String active = FIRST_PROFILE;
	private List<String> names = List.of();
	private boolean unsaved;
	private long changedAt;

	public ConfigManager(Path configFolder) {
		folder = configFolder.resolve("novaclient");
		oldFile = configFolder.resolve("liamclient.json");
	}

	public void loadAll() {
		Modules.all().forEach(Module::restoreDefaults);
		if (Files.exists(clientFile())) {
			try {
				JsonObject root = readJson(clientFile());
				ProfileCodec.readSettings(ClientSettings.INSTANCE, ProfileCodec.object(root, "client"));
				if (root.has("profile")) {
					active = root.get("profile").getAsString();
				}
				readFriends(root);
			} catch (IOException | RuntimeException exception) {
				// A broken file must never stop the game from starting.
				NovaClient.LOGGER.warn("Could not read {}, using default settings", clientFile(), exception);
				keepBroken(clientFile());
			}
		}
		Path source = Files.exists(profileFile(active)) || !Files.exists(oldFile) ? profileFile(active) : oldFile;
		if (Files.exists(source)) {
			try {
				JsonObject root = readJson(source);
				if (source.equals(oldFile)) {
					readFriends(root);
					// These two had their key in the game's own controls menu.
					ProfileCodec.object(ProfileCodec.object(root, "modules"), "zoom").remove("key");
					ProfileCodec.object(ProfileCodec.object(root, "modules"), "freelook").remove("key");
				}
				ProfileCodec.apply(root);
			} catch (IOException | RuntimeException exception) {
				NovaClient.LOGGER.warn("Could not read {}, using default settings", source, exception);
				keepBroken(source);
			}
		}
		refreshNames();
		if (!names.contains(active)) {
			save();
		}
	}

	private static void readFriends(JsonObject root) {
		if (root.has("friends")) {
			root.getAsJsonArray("friends").forEach(name -> Friends.add(name.getAsString()));
		}
	}

	/** The next save would overwrite a damaged file, so keep a copy for the user. */
	private static void keepBroken(Path file) {
		try {
			Files.copy(file, file.resolveSibling(file.getFileName() + ".defekt"), StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException exception) {
			NovaClient.LOGGER.warn("Could not back up {}", file, exception);
		}
	}

	// Saving

	/** Call after every change; writes the file shortly afterwards if autosave is on. */
	public void changed() {
		unsaved = true;
		changedAt = System.currentTimeMillis();
	}

	public boolean hasUnsavedChanges() {
		return unsaved;
	}

	/** Called every tick. */
	public void tick() {
		if (unsaved && ClientSettings.INSTANCE.autosave() && System.currentTimeMillis() - changedAt > SAVE_DELAY_MILLIS) {
			save();
		}
	}

	/** Called when the game closes. */
	public void close() {
		if (unsaved && ClientSettings.INSTANCE.autosave()) {
			save();
		} else {
			saveClient();
		}
	}

	/** Writes the active profile and the client settings now. */
	public boolean save() {
		unsaved = false;
		boolean ok = write(profileFile(active), ProfileCodec.write()) && saveClient();
		refreshNames();
		return ok;
	}

	private boolean saveClient() {
		JsonObject root = new JsonObject();
		root.addProperty("profile", active);
		root.add("client", ProfileCodec.writeSettings(ClientSettings.INSTANCE));
		root.add("friends", GSON.toJsonTree(Friends.all()));
		return write(clientFile(), root);
	}

	// Profiles

	public String activeProfile() {
		return active;
	}

	/** Names of all profiles, sorted. */
	public List<String> profiles() {
		return names;
	}

	/** Creates a profile with the current settings and switches to it. */
	public void create(String name) throws ConfigException {
		String valid = checkName(name, null);
		saveBeforeSwitch();
		active = valid;
		if (!save()) {
			throw new ConfigException("Das Profil konnte nicht gespeichert werden.");
		}
	}

	public void load(String name) throws ConfigException {
		JsonObject root = readProfile(name);
		if (!name.equals(active)) {
			saveBeforeSwitch();
		}
		active = name;
		ProfileCodec.apply(root);
		unsaved = false;
		saveClient();
	}

	public void rename(String oldName, String newName) throws ConfigException {
		String valid = checkName(newName, oldName);
		if (valid.equals(oldName)) {
			return;
		}
		if (oldName.equals(active)) {
			saveBeforeSwitch();
		}
		try {
			// Via a third name, because Windows ignores upper and lower case.
			Path middle = profileFile(oldName).resolveSibling(valid + ".tmp");
			Files.move(profileFile(oldName), middle, StandardCopyOption.REPLACE_EXISTING);
			Files.move(middle, profileFile(valid));
		} catch (IOException exception) {
			NovaClient.LOGGER.warn("Could not rename profile {}", oldName, exception);
			throw new ConfigException("Das Profil konnte nicht umbenannt werden.");
		}
		if (oldName.equals(active)) {
			active = valid;
			saveClient();
		}
		refreshNames();
	}

	public void delete(String name) throws ConfigException {
		if (names.size() <= 1) {
			throw new ConfigException("Das letzte Profil kann nicht gelöscht werden.");
		}
		try {
			Files.deleteIfExists(profileFile(name));
		} catch (IOException exception) {
			NovaClient.LOGGER.warn("Could not delete profile {}", name, exception);
			throw new ConfigException("Das Profil konnte nicht gelöscht werden.");
		}
		refreshNames();
		if (name.equals(active)) {
			unsaved = false;
			load(names.getFirst());
		}
	}

	/** All modules back to default in the active profile. */
	public void restoreDefaults() {
		Modules.all().forEach(Module::restoreDefaults);
		changed();
	}

	// Import and export

	/** The profile as JSON text; the active one includes unsaved changes. */
	public String exportJson(String name) throws ConfigException {
		return GSON.toJson(name.equals(active) ? ProfileCodec.write() : readProfile(name));
	}

	/** Writes the profile into the export folder and returns the file. */
	public Path exportFile(String name) throws ConfigException {
		Path file = folder.resolve("exports").resolve(name + ".json");
		JsonObject json = name.equals(active) ? ProfileCodec.write() : readProfile(name);
		if (!write(file, json)) {
			throw new ConfigException("Die Datei konnte nicht geschrieben werden.");
		}
		return file;
	}

	/** Adds a profile from JSON text, switches to it and returns its name. */
	public String importJson(String text, String wantedName) throws ConfigException {
		JsonObject root;
		try {
			root = JsonParser.parseString(text).getAsJsonObject();
		} catch (JsonParseException | IllegalStateException exception) {
			throw new ConfigException("Das ist kein gültiges Profil (kein JSON).");
		}
		JsonObject modules = ProfileCodec.object(root, "modules");
		if (Modules.all().stream().noneMatch(module -> modules.has(module.id()))) {
			throw new ConfigException("Darin sind keine NOVA-Einstellungen.");
		}
		String name = freeName(wantedName);
		if (!write(profileFile(name), root)) {
			throw new ConfigException("Das Profil konnte nicht gespeichert werden.");
		}
		refreshNames();
		load(name);
		return name;
	}

	public String importFile(Path file) throws ConfigException {
		try {
			if (Files.size(file) > 2_000_000) {
				throw new ConfigException("Die Datei ist zu groß für ein Profil.");
			}
			return importJson(Files.readString(file, StandardCharsets.UTF_8), file.getFileName().toString().replaceFirst("(?i)\\.json$", ""));
		} catch (IOException exception) {
			throw new ConfigException("Die Datei konnte nicht gelesen werden.");
		}
	}

	private String freeName(String wanted) {
		String base = wanted.replaceAll("[^\\p{L}\\p{N} _-]", "").strip();
		base = base.isEmpty() || isReserved(base) ? "Import" : base.substring(0, Math.min(base.length(), MAX_NAME - 4)).strip();
		String name = base;
		for (int number = 2; exists(name); number++) {
			name = base + " " + number;
		}
		return name;
	}

	// Files

	private String checkName(String name, String except) throws ConfigException {
		String trimmed = name.strip();
		if (trimmed.isEmpty()) {
			throw new ConfigException("Bitte gib einen Namen ein.");
		}
		if (trimmed.length() > MAX_NAME || !trimmed.matches("[\\p{L}\\p{N} _-]+")) {
			throw new ConfigException("Nur Buchstaben, Zahlen, Leerzeichen, - und _ (höchstens " + MAX_NAME + ").");
		}
		if (isReserved(trimmed)) {
			throw new ConfigException("Dieser Name ist unter Windows nicht erlaubt.");
		}
		if (!trimmed.equalsIgnoreCase(except) && exists(trimmed)) {
			throw new ConfigException("Ein Profil mit diesem Namen gibt es schon.");
		}
		return trimmed;
	}

	/** Names Windows reserves for devices. */
	private static boolean isReserved(String name) {
		return name.toUpperCase(Locale.ROOT).matches("CON|PRN|AUX|NUL|COM\\d|LPT\\d");
	}

	private boolean exists(String name) {
		return names.stream().anyMatch(name::equalsIgnoreCase);
	}

	/** Unsaved changes belong to the old profile, unless the user wants to save by hand. */
	private void saveBeforeSwitch() {
		if (unsaved && ClientSettings.INSTANCE.autosave()) {
			save();
		}
	}

	private JsonObject readProfile(String name) throws ConfigException {
		try {
			return readJson(profileFile(name));
		} catch (IOException | RuntimeException exception) {
			NovaClient.LOGGER.warn("Could not read profile {}", name, exception);
			throw new ConfigException("Das Profil \"" + name + "\" konnte nicht gelesen werden.");
		}
	}

	private void refreshNames() {
		List<String> found = new ArrayList<>();
		if (Files.isDirectory(folder.resolve("profiles"))) {
			try (Stream<Path> files = Files.list(folder.resolve("profiles"))) {
				files.map(file -> file.getFileName().toString())
						.filter(name -> name.endsWith(".json"))
						.map(name -> name.substring(0, name.length() - 5))
						.sorted(String.CASE_INSENSITIVE_ORDER)
						.forEach(found::add);
			} catch (IOException exception) {
				NovaClient.LOGGER.warn("Could not list profiles", exception);
			}
		}
		names = List.copyOf(found);
	}

	private Path clientFile() {
		return folder.resolve("client.json");
	}

	private Path profileFile(String name) {
		return folder.resolve("profiles").resolve(name + ".json");
	}

	private static JsonObject readJson(Path file) throws IOException {
		return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
	}

	private static boolean write(Path file, JsonObject json) {
		try {
			Files.createDirectories(file.getParent());
			Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
			Files.writeString(temporary, GSON.toJson(json), StandardCharsets.UTF_8);
			Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
			return true;
		} catch (IOException exception) {
			NovaClient.LOGGER.warn("Could not save {}", file, exception);
			return false;
		}
	}
}
