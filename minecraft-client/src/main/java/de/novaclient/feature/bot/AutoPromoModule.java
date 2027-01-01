package de.novaclient.feature.bot;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import net.minecraft.client.Minecraft;

/** Writes a text of your own again and again, with a long pause. */
public final class AutoPromoModule extends Module {
	private final TextSetting message = text("message", "Nachricht oder Befehl", "", "zum Beispiel: Besucht meinen Shop!");
	private final NumberSetting minutes = number("minutes", "Alle ... Minuten", 10, 3, 60, 1);
	private int wait;

	public AutoPromoModule() {
		super("auto_promo", "Auto Promo", Category.BOTS, "Schreibt deinen Werbetext alle paar Minuten in den Chat.");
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
		wait = minutes.asInt() * 60 * 20;
		String text = message.get().trim();
		if (text.startsWith("/")) {
			client.player.connection.sendCommand(text.substring(1));
		} else {
			client.player.connection.sendChat(text);
		}
	}
}
