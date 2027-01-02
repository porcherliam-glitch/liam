package de.novaclient.feature.player;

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

/** Sends one or more commands with one key. */
public final class CommandMacroModule extends Module {
	private final ModeSetting command = mode("command", "Befehl", "/home", "/spawn", "/sell hand", "/sell all", "/tpaccept", "/rtp", "/back", "/ec", "/shop", "/ah", "Eigener Befehl (unten)");
	private final TextSetting own = text("own", "Eigene Befehle", "", "zum Beispiel /warp pvp; /kit start");
	private final NumberSetting pause = number("pause", "Pause dazwischen (Sek.)", 1, 0.5, 10, 0.5);
	private final BoolSetting message = bool("message", "Zeigen, was geschickt wurde", true);
	private List<String> lines = List.of();
	private int next;
	private int wait;

	public CommandMacroModule() {
		super("command_macro", "Home Macro", Category.PLAYER, "Eigene Taste: schickt einen Befehl wie /home oder mehrere nacheinander, mit Strichpunkt getrennt (Silent Home).");
		own.showIf(() -> command.index() == 10);
		pause.showIf(() -> command.index() == 10);
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		String text = command.index() == command.options().size() - 1 ? own.get() : command.get();
		lines = Arrays.stream(text.split(";")).map(String::trim).filter(line -> !line.isEmpty()).toList();
		next = 0;
		wait = 0;
	}

	@Override
	public void onTick(Minecraft client) {
		if (--wait > 0) {
			return;
		}
		if (next < lines.size()) {
			String line = lines.get(next++);
			if (line.startsWith("/")) {
				client.player.connection.sendCommand(line.substring(1));
			} else {
				client.player.connection.sendChat(line);
			}
			if (message.on()) {
				Toasts.success(name(), line);
			}
			wait = (int) (pause.get() * 20);
		}
		if (next >= lines.size()) {
			setEnabled(false);
		}
	}
}
