package de.novaclient.feature.misc;

import java.util.List;
import java.util.Locale;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import net.minecraft.client.Minecraft;

public final class AutoGgModule extends Module {
	private static final List<String> TRIGGERS = List.of("won the game", "winner:", "victory!", "hat gewonnen", "gewinner:");

	private long lastSent;

	public AutoGgModule() {
		super("auto_gg", "Auto GG", Category.MISC, "Schreibt \"gg\", wenn eine Runde vorbei ist.");
	}

	/** Called for every server message. */
	public void onGameMessage(String message) {
		String lower = message.toLowerCase(Locale.ROOT);
		Minecraft client = Minecraft.getInstance();
		if (isEnabled() && client.getConnection() != null && System.currentTimeMillis() - lastSent > 10_000
				&& TRIGGERS.stream().anyMatch(lower::contains)) {
			lastSent = System.currentTimeMillis();
			client.getConnection().sendChat("gg");
		}
	}
}
