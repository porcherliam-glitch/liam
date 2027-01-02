package de.novaclient.module;

import de.novaclient.ui.render.Icon;

/** The twelve sections of the menu. */
public enum Category {
	COMBAT("Combat", Icon.COMBAT, 0xFFFF6B7A, "Kämpfen, zielen, ausrüsten"),
	RAGE("Rage", Icon.RAGE, 0xFFFF9345, "HvH: alles, was im Kampf Client gegen Client zählt - fällt sofort auf"),
	MOVEMENT("Movement", Icon.MOVEMENT, 0xFF56C7FF, "Laufen, fliegen, klettern"),
	PLAYER("Player", Icon.PLAYER, 0xFF5FE3A1, "Hilfen für deine Figur"),
	RENDER("Render", Icon.RENDER, 0xFFA48BFF, "Was du siehst und wie"),
	WORLD("World", Icon.WORLD, 0xFF46DCC6, "Blöcke, Kisten, Wetter und Zeit"),
	FINDER("Finder", Icon.SEARCH, 0xFFFFD166, "Basen, Spawner, Spieler und Schätze finden"),
	BOTS("Bots", Icon.PLAY, 0xFF7C97FF, "Läuft, gräbt, baut und handelt von selbst"),
	EXPLOITS("Exploits", Icon.EXPLOITS, 0xFFFF7AC8, "Hebelt Spielregeln aus - auf Servern fast immer verboten"),
	MISC("Misc", Icon.MISC, 0xFFA9B8D9, "Alles andere"),
	HUD("HUD", Icon.HUD, 0xFF63DDFF, "Anzeigen auf dem Bildschirm"),
	COSMETICS("Cosmetics", Icon.COSMETICS, 0xFFE086FF, "Effekte, die nur du siehst"),
	SETTINGS("Settings", Icon.SETTINGS, 0xFFB8BDD0, "Aussehen, Bedienung und Profile");

	private final String title;
	private final Icon icon;
	private final int color;
	private final String description;

	Category(String title, Icon icon, int color, String description) {
		this.title = title;
		this.icon = icon;
		this.color = color;
		this.description = description;
	}

	public String title() {
		return title;
	}

	public Icon icon() {
		return icon;
	}

	/** Own color of the category in the menu. */
	public int color() {
		return color;
	}

	public String description() {
		return description;
	}
}
