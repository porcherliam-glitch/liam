package de.novaclient.feature.bot;

import java.util.Arrays;
import java.util.Locale;

import de.novaclient.feature.misc.Friends;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import net.minecraft.client.Minecraft;

/** Accepts teleport requests of your friends. */
public final class AutoTpaModule extends Module {
	private final TextSetting words = text("words", "Woran er Anfragen erkennt", "tpa, teleport", "tpa, teleport");
	private final TextSetting command = text("command", "Antwort", "/tpaccept", "/tpaccept");
	private final BoolSetting onlyFriends = bool("only_friends", "Nur von Freunden", true);
	private final NumberSetting delay = number("delay", "Warten (Ticks)", 10, 0, 100, 5);
	private int wait = -1;

	public AutoTpaModule() {
		super("auto_tpa", "Auto TPA", Category.BOTS, "Nimmt Teleport-Anfragen von Freunden an.");
	}

	/** Called for every message of the server. */
	public void onMessage(String message) {
		if (isEnabled() && wait < 0 && Arrays.stream(words.get().toLowerCase(Locale.ROOT).split(",")).anyMatch(word -> !word.isBlank() && message.toLowerCase(Locale.ROOT).contains(word.trim())) && (!onlyFriends.on() || Friends.all().stream().anyMatch(message::contains))) {
			wait = delay.asInt();
		}
	}

	/** For the test. */
	public boolean isAnswering() {
		return wait >= 0;
	}

	@Override
	public void onTick(Minecraft client) {
		if (wait >= 0 && --wait < 0) {
			String text = command.get().trim();
			client.player.connection.sendCommand(text.startsWith("/") ? text.substring(1) : text);
		}
	}
}
