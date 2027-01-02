package de.novaclient.util;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.contents.TranslatableContents;

/** Tells real chests from the menus that servers build out of chests. */
public final class Containers {
	private Containers() {
	}

	/** Real chests have names of the game, menus of servers have their own. */
	public static boolean isMenu(Minecraft client) {
		return client.screen != null && !(client.screen.getTitle().getContents() instanceof TranslatableContents words && words.getKey().startsWith("container."));
	}
}
