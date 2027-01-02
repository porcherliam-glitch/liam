package de.novaclient.feature.bot;

import java.util.Arrays;
import java.util.Locale;

import de.novaclient.feature.misc.Friends;
import de.novaclient.fx.Combat;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.component.Toasts;
import net.minecraft.client.Minecraft;

/** Accepts teleport requests of your friends. */
public final class AutoTpaModule extends Module {
	private final TextSetting words = text("words", "Woran er Anfragen erkennt", "tpa, teleport", "tpa, teleport");
	private final TextSetting command = text("command", "Antwort", "/tpaccept", "/tpaccept");
	private final BoolSetting onlyFriends = bool("only_friends", "Nur von Freunden", true);
	private final NumberSetting delay = number("delay", "Warten (Ticks)", 10, 0, 100, 5);
	private final BoolSetting deny = bool("deny", "Fremde gleich ablehnen", false);
	private final TextSetting denial = text("denial", "Antwort an Fremde", "/tpdeny", "/tpdeny");
	private final BoolSetting peace = bool("peace", "Nicht mitten im Kampf annehmen", true);
	private final BoolSetting show = bool("show", "Melden, wer angenommen wurde", true);
	private String who = "";
	private boolean refuse;
	private int wait = -1;

	public AutoTpaModule() {
		super("auto_tpa", "Auto TPA", Category.BOTS, "Nimmt Teleport-Anfragen von Freunden an und lehnt Fremde auf Wunsch ab.");
		denial.showIf(deny::on);
	}

	/** Called for every message of the server. */
	public void onMessage(String message) {
		String lower = message.toLowerCase(Locale.ROOT);
		if (!isEnabled() || wait >= 0 || Arrays.stream(words.get().toLowerCase(Locale.ROOT).split(",")).noneMatch(word -> !word.isBlank() && lower.contains(word.trim()))) {
			return;
		}
		String friend = Friends.all().stream().filter(message::contains).findFirst().orElse("");
		refuse = onlyFriends.on() && friend.isEmpty();
		if (!refuse || deny.on()) {
			who = friend.isEmpty() ? "Fremder" : friend;
			wait = delay.asInt();
		}
	}

	/** For the test. */
	public boolean isAnswering() {
		return wait >= 0;
	}

	@Override
	public void onTick(Minecraft client) {
		if (wait == 0 && peace.on() && !refuse && Combat.target() != null) {
			return;
		}
		if (wait >= 0 && --wait < 0) {
			String text = (refuse ? denial : command).get().trim();
			if (show.on()) {
				Toasts.info(name(), refuse ? "Anfrage abgelehnt" : "Anfrage von " + who + " angenommen");
			}
			client.player.connection.sendCommand(text.startsWith("/") ? text.substring(1) : text);
		}
	}
}
