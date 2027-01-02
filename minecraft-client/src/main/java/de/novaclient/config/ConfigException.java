package de.novaclient.config;

/** Something the user can fix; the message is shown in the menu. */
public final class ConfigException extends Exception {
	public ConfigException(String message) {
		super(message);
	}
}
