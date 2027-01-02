package de.novaclient.ui.games;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import de.novaclient.NovaClient;
import net.minecraft.client.Minecraft;

/** The best results of the small games, kept in a file. */
final class Records {
	private static final Properties BEST = new Properties();
	private static boolean loaded;

	private Records() {
	}

	private static Path file() {
		return Minecraft.getInstance().gameDirectory.toPath().resolve("config/novaclient/games.properties");
	}

	static int get(String game) {
		if (!loaded) {
			loaded = true;
			if (Files.exists(file())) {
				try (Reader reader = Files.newBufferedReader(file())) {
					BEST.load(reader);
				} catch (IOException | IllegalArgumentException exception) {
					NovaClient.LOGGER.warn("Could not read the records of the small games", exception);
				}
			}
		}
		try {
			return Integer.parseInt(BEST.getProperty(game, "0"));
		} catch (NumberFormatException exception) {
			return 0;
		}
	}

	static void set(String game, int value) {
		BEST.setProperty(game, String.valueOf(value));
		try {
			Files.createDirectories(file().getParent());
			try (Writer writer = Files.newBufferedWriter(file())) {
				BEST.store(writer, "NOVA");
			}
		} catch (IOException exception) {
			NovaClient.LOGGER.warn("Could not write the records of the small games", exception);
		}
	}
}
