package de.novaclient.module;

import de.novaclient.ui.render.Icon;

/** The ten sections of the menu. */
public enum Category {
	COMBAT("Combat", Icon.COMBAT, "Kämpfen, zielen, ausrüsten"),
	MOVEMENT("Movement", Icon.MOVEMENT, "Laufen, fliegen, klettern"),
	PLAYER("Player", Icon.PLAYER, "Hilfen für deine Figur"),
	RENDER("Render", Icon.RENDER, "Was du siehst und wie"),
	WORLD("World", Icon.WORLD, "Blöcke, Kisten, Wetter und Zeit"),
	EXPLOITS("Exploits", Icon.EXPLOITS, "Hebelt Spielregeln aus - auf Servern fast immer verboten"),
	MISC("Misc", Icon.MISC, "Alles andere"),
	HUD("HUD", Icon.HUD, "Anzeigen auf dem Bildschirm"),
	COSMETICS("Cosmetics", Icon.COSMETICS, "Effekte, die nur du siehst"),
	SETTINGS("Settings", Icon.SETTINGS, "Aussehen, Bedienung und Profile");

	private final String title;
	private final Icon icon;
	private final String description;

	Category(String title, Icon icon, String description) {
		this.title = title;
		this.icon = icon;
		this.description = description;
	}

	public String title() {
		return title;
	}

	public Icon icon() {
		return icon;
	}

	public String description() {
		return description;
	}
}
