package de.novaclient.feature.player;

import de.novaclient.fx.Marks;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class AutoRespawnModule extends Module {
	private final NumberSetting delay = number("delay", "Warten (Ticks)", 0, 0, 100, 5);
	private final BoolSetting coordinates = bool("coordinates", "Todesort in den Chat schreiben (nur für dich)", false);
	private final TextSetting command = text("command", "Danach diesen Befehl schicken", "", "zum Beispiel /back oder /home");
	private final BoolSetting effect = bool("effect", "Lichtwelle beim Einsteigen", true);
	private final BoolSetting count = bool("count", "Zählen, wie oft du gestorben bist", false);
	private int deaths;
	private int dead;
	private int after = -1;
	private Vec3 place;

	public AutoRespawnModule() {
		super("auto_respawn", "AutoRespawn", Category.PLAYER, "Nach dem Tod sofort wieder einsteigen.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen instanceof DeathScreen) {
			place = place == null ? client.player.position() : place;
			if (dead++ >= delay.asInt()) {
				client.player.respawn();
				client.setScreen(null);
				after = 20;
				deaths++;
			}
			return;
		}
		dead = 0;
		if (after >= 0 && client.player.isAlive() && --after < 0) {
			if (coordinates.on() && place != null) {
				client.gui.getChat().addMessage(Component.literal("Gestorben bei " + Mth.floor(place.x) + " " + Mth.floor(place.y) + " " + Mth.floor(place.z)));
			}
			if (effect.on()) {
				Marks.arrival(client.player.position(), ThemeManager.primary(), 1.4F);
			}
			if (count.on()) {
				Toasts.info(name(), "Schon " + deaths + "-mal gestorben in dieser Runde");
			}
			place = null;
			String text = command.get().trim();
			if (!text.isEmpty()) {
				client.player.connection.sendCommand(text.startsWith("/") ? text.substring(1) : text);
			}
		}
	}
}
