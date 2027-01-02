package de.novaclient.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import de.novaclient.NovaClient;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;

/** Writes what was found into a text file, so that nothing gets lost after leaving. */
public final class Finds {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

	private Finds() {
	}

	private static Path file() {
		return Minecraft.getInstance().gameDirectory.toPath().resolve("config/novaclient/funde.txt");
	}

	public static void write(String module, String text, Vec3 place) {
		Minecraft client = Minecraft.getInstance();
		String where = client.getCurrentServer() != null ? client.getCurrentServer().ip : "Einzelspieler";
		String world = client.level == null ? "" : client.level.dimension().identifier().getPath();
		String line = String.format(Locale.GERMANY, "%s | %s | %s | %s | %s | %d %d %d%n", LocalDateTime.now().format(TIME), where, world, module, text, Math.round(place.x), Math.round(place.y), Math.round(place.z));
		// Files are slow; the game must not wait for them.
		Util.ioPool().execute(() -> {
			try {
				Files.createDirectories(file().getParent());
				Files.writeString(file(), line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
			} catch (IOException exception) {
				NovaClient.LOGGER.warn("Could not write down a find", exception);
			}
		});
	}

	public static void openFolder() {
		try {
			Files.createDirectories(file().getParent());
			Util.getPlatform().openPath(file().getParent());
		} catch (IOException exception) {
			NovaClient.LOGGER.warn("Could not open the folder with the finds", exception);
		}
	}
}
