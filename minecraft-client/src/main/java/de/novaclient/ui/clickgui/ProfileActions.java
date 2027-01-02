package de.novaclient.ui.clickgui;

import java.nio.file.Path;
import java.util.List;

import de.novaclient.NovaClient;
import de.novaclient.config.ConfigException;
import de.novaclient.config.ConfigManager;
import de.novaclient.ui.component.Dialog;
import de.novaclient.ui.component.NovaScreen;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.render.Icon;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

/** What the profile buttons do, including questions and messages. */
final class ProfileActions {
	private final NovaScreen screen;

	ProfileActions(NovaScreen screen) {
		this.screen = screen;
	}

	private static ConfigManager config() {
		return NovaClient.config();
	}

	private static void show(ConfigException exception) {
		Toasts.error("Das hat nicht geklappt", exception.getMessage());
	}

	void save() {
		if (config().save()) {
			Toasts.success("Gespeichert", "Profil \"" + config().activeProfile() + "\"");
		} else {
			Toasts.error("Nicht gespeichert", "Die Datei konnte nicht geschrieben werden.");
		}
	}

	void create() {
		screen.open(Dialog.input("Neues Profil", "Das neue Profil übernimmt alle jetzigen Einstellungen.", "Erstellen", Icon.PLUS, "", name -> {
			config().create(name);
			Toasts.success("Profil erstellt", name.strip());
		}));
	}

	void load(String name) {
		try {
			config().load(name);
			Toasts.success("Profil geladen", name);
		} catch (ConfigException exception) {
			show(exception);
		}
	}

	void rename(String name) {
		screen.open(Dialog.input("Profil umbenennen", "Neuer Name für \"" + name + "\":", "Umbenennen", Icon.EDIT, name, newName -> {
			config().rename(name, newName);
			Toasts.success("Umbenannt", newName.strip());
		}));
	}

	void delete(String name) {
		screen.open(Dialog.question("Profil löschen?", "\"" + name + "\" wird endgültig gelöscht.", "Löschen", true, text -> {
			config().delete(name);
			Toasts.success("Gelöscht", name);
		}));
	}

	void copy(String name) {
		try {
			Minecraft.getInstance().keyboardHandler.setClipboard(config().exportJson(name));
			Toasts.success("Kopiert", "\"" + name + "\" ist in der Zwischenablage.");
		} catch (ConfigException exception) {
			show(exception);
		}
	}

	void export(String name) {
		try {
			Path file = config().exportFile(name);
			Toasts.success("Exportiert", file.getFileName() + " im Ordner exports");
			Util.getPlatform().openPath(file.getParent());
		} catch (ConfigException exception) {
			show(exception);
		}
	}

	void importClipboard() {
		String text = Minecraft.getInstance().keyboardHandler.getClipboard();
		if (text.isBlank()) {
			Toasts.error("Zwischenablage ist leer", "Kopiere ein Profil oder ziehe eine Datei hierher.");
			return;
		}
		try {
			Toasts.success("Profil importiert", config().importJson(text, "Import"));
		} catch (ConfigException exception) {
			show(exception);
		}
	}

	void importFiles(List<Path> files) {
		for (Path file : files) {
			try {
				Toasts.success("Profil importiert", config().importFile(file));
			} catch (ConfigException exception) {
				Toasts.error(file.getFileName().toString(), exception.getMessage());
			}
		}
	}

	void restoreDefaults() {
		screen.open(Dialog.question("Alles auf Standard?", "Alle Module, Tasten und Anzeigen im Profil \"" + config().activeProfile()
				+ "\" werden zurückgesetzt. Farben und andere Profile bleiben.", "Zurücksetzen", true, text -> {
			config().restoreDefaults();
			Toasts.success("Zurückgesetzt", "Alle Module haben wieder Standardwerte.");
		}));
	}
}
