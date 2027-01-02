package de.novaclient.feature.bot;

import java.util.Arrays;
import java.util.List;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.component.Toasts;
import net.minecraft.client.Minecraft;

/** Writes a text of your own again and again, with a long pause. */
public final class AutoPromoModule extends Module {
	private final TextSetting message = text("message", "Nachricht oder Befehl", "", "mehrere mit | trennen: Shop offen! | /ad Kommt vorbei");
	private final NumberSetting minutes = number("minutes", "Alle ... Minuten", 10, 3, 60, 1);
	private final ModeSetting order = mode("order", "Mehrere Texte", "Der Reihe nach", "Zufällig");
	private final NumberSetting least = number("least", "Nur ab so vielen Spielern", 1, 1, 100, 1);
	private final BoolSetting show = bool("show", "Melden, wenn geschrieben wurde", true);
	private int next;
	private int wait;

	public AutoPromoModule() {
		super("auto_promo", "Auto Promo", Category.BOTS, "Schreibt einen oder mehrere eigene Texte alle paar Minuten in den Chat.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		wait = 20;
	}

	@Override
	public void onTick(Minecraft client) {
		if (message.get().isBlank() || --wait > 0) {
			return;
		}
		if (client.player.connection.getOnlinePlayers().size() < least.asInt()) {
			wait = 200;
			return;
		}
		wait = minutes.asInt() * 60 * 20;
		List<String> texts = Arrays.stream(message.get().split("\\|")).map(String::trim).filter(part -> !part.isEmpty()).toList();
		if (texts.isEmpty()) {
			return;
		}
		String text = texts.get(order.index() == 1 ? client.player.getRandom().nextInt(texts.size()) : next++ % texts.size());
		if (show.on()) {
			Toasts.info(name(), "Geschrieben, das nächste Mal in " + minutes.asInt() + " Minuten");
		}
		if (text.startsWith("/")) {
			client.player.connection.sendCommand(text.substring(1));
		} else {
			client.player.connection.sendChat(text);
		}
	}
}
