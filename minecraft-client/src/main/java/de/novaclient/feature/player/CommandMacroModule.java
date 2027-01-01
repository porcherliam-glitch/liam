package de.novaclient.feature.player;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.TextSetting;
import net.minecraft.client.Minecraft;

/** Sends a command with one key. */
public final class CommandMacroModule extends Module {
	private final ModeSetting command = mode("command", "Befehl", "/home", "/spawn", "/sell hand", "/sell all", "/tpaccept", "/rtp", "/back", "/ec", "/shop", "/ah", "Eigener Befehl (unten)");
	private final TextSetting own = text("own", "Eigener Befehl", "", "zum Beispiel /warp pvp");

	public CommandMacroModule() {
		super("command_macro", "Home Macro", Category.PLAYER, "Eigene Taste: schickt einen Befehl wie /home oder /sell (Silent Home).");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	public void onTick(Minecraft client) {
		setEnabled(false);
		String text = command.index() == command.options().size() - 1 ? own.get().trim() : command.get();
		if (!text.isEmpty()) {
			client.player.connection.sendCommand(text.startsWith("/") ? text.substring(1) : text);
		}
	}
}
