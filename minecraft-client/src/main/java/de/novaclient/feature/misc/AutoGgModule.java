package de.novaclient.feature.misc;

import java.util.Arrays;
import java.util.Locale;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.RangeSetting;
import de.novaclient.setting.TextSetting;
import net.minecraft.client.Minecraft;

public final class AutoGgModule extends Module {
	private final TextSetting text = text("text", "Nachricht", "gg", "gg");
	private final TextSetting triggers = text("triggers", "Wenn das im Chat steht", "won the game, winner:, victory!, hat gewonnen, gewinner:", "won the game, hat gewonnen");
	private final RangeSetting delay = range("delay", "Warten (Sek.)", 0.5, 1.5, 0, 10, 0.5);
	private final NumberSetting pause = number("pause", "Höchstens alle (Sek.)", 10, 5, 120, 5);
	private long lastSent;
	private int wait = -1;

	public AutoGgModule() {
		super("auto_gg", "Auto GG", Category.MISC, "Schreibt \"gg\" oder deinen eigenen Text, wenn eine Runde vorbei ist.");
	}

	/** Called for every server message. */
	public void onGameMessage(String message) {
		String lower = message.toLowerCase(Locale.ROOT);
		if (isEnabled() && wait < 0 && System.currentTimeMillis() - lastSent > pause.asInt() * 1000L
				&& Arrays.stream(triggers.get().toLowerCase(Locale.ROOT).split(",")).anyMatch(part -> !part.isBlank() && lower.contains(part.trim()))) {
			wait = (int) (delay.random() * 20);
			lastSent = System.currentTimeMillis();
		}
	}

	@Override
	public void onTick(Minecraft client) {
		if (wait >= 0 && wait-- == 0 && !text.get().isBlank()) {
			client.getConnection().sendChat(text.get().trim());
		}
	}
}
