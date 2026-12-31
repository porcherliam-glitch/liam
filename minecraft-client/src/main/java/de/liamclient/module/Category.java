package de.liamclient.module;

public enum Category {
	COMBAT("Kampf"),
	MOVEMENT("Bewegung"),
	PLAYER("Spieler"),
	VISUAL("Optik"),
	COSMETIC("Kosmetik"),
	HUD("Anzeigen"),
	MISC("Sonstiges");

	private final String title;

	Category(String title) {
		this.title = title;
	}

	public String title() {
		return title;
	}
}
