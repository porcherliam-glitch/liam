package de.novaclient.feature.combat;

import java.util.Locale;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.TextSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.player.Player;

/** Fighting modules leave figures of the server alone. */
public final class IgnoreNpcsModule extends Module {
	private final TextSetting names = text("names", "Diese Namen nie angreifen", "", "Händler, Banker");

	public IgnoreNpcsModule() {
		super("ignore_npcs", "Ignore NPCs", Category.COMBAT, "Kampf-Module greifen keine Server-Figuren (NPCs) an.");
		defaults(true, NO_KEY);
	}

	public boolean ignores(Player player) {
		if (isEnabled() && !names.get().isBlank()) {
			String name = player.getName().getString();
			for (String one : names.get().split("[,;]")) {
				if (!one.isBlank() && name.toLowerCase(Locale.ROOT).contains(one.trim().toLowerCase(Locale.ROOT))) {
					return true;
				}
			}
		}
		Minecraft client = Minecraft.getInstance();
		// Real players are in the list of players and do not have an id of version 2.
		return isEnabled() && player instanceof RemotePlayer && !(player.getId() < 0)
				&& (player.getUUID().version() == 2 || client.getConnection() != null && client.getConnection().getPlayerInfo(player.getUUID()) == null);
	}
}
