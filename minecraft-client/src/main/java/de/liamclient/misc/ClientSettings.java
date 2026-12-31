package de.liamclient.misc;

import de.liamclient.module.Category;
import de.liamclient.module.Module;
import de.liamclient.setting.BoolSetting;
import de.liamclient.setting.ModeSetting;

/** Look and behaviour of the client itself. */
public final class ClientSettings extends Module {
	private final ModeSetting accent = mode("accent", "Farbe", "Lila", "Blau", "Rot", "Grün", "Pink", "Weiß");
	private final BoolSetting notifications = bool("notifications", "Meldungen", true);

	public ClientSettings() {
		super("client", "Client-Einstellungen", Category.MISC, "Farbe und Meldungen.");
	}

	@Override
	public boolean toggleable() {
		return false;
	}

	public String accent() {
		return accent.get();
	}

	public boolean notifications() {
		return notifications.on();
	}
}
