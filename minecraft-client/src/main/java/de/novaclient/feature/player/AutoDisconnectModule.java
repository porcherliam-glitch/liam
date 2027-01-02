package de.novaclient.feature.player;

import de.novaclient.fx.SoundFx;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

public final class AutoDisconnectModule extends Module {
	private final NumberSetting health = number("health", "Unter Leben", 6, 1, 19, 1);

	private final ModeSetting action = mode("action", "Was tun", "Server verlassen", "Befehl schicken", "Nur warnen");
	private final TextSetting command = text("command", "Befehl", "/home", "zum Beispiel /home oder /spawn");
	private final BoolSetting popped = bool("popped", "Auch, wenn ein Totem verbraucht wurde", false);
	private int hadTotems = -1;
	private int pause;
	private final BoolSetting totems = bool("totems", "Erst wenn kein Totem mehr da ist", false);
	private final BoolSetting players = bool("players", "Auch, wenn ein Fremder näher kommt", false);
	private final NumberSetting range = number("range", "Fremder näher als (Blöcke)", 20, 4, 100, 2);

	public AutoDisconnectModule() {
		super("auto_disconnect", "AutoDisconnect", Category.PLAYER, "Verlässt den Server, schickt einen Befehl oder warnt, wenn du fast tot bist oder ein Fremder kommt.");
		command.showIf(() -> action.index() == 1);
		range.showIf(players::on);
	}

	@Override
	public void onTick(Minecraft client) {
		int now = Hotbar.countAll(client, Items.TOTEM_OF_UNDYING);
		boolean pop = popped.on() && hadTotems > now && client.player.hurtTime > 0;
		hadTotems = now;
		pause--;
		boolean low = client.player.getHealth() > 0 && client.player.getHealth() < health.asInt() && !(totems.on() && Hotbar.count(client, Items.TOTEM_OF_UNDYING) > 0);
		boolean stranger = players.on() && client.level.players().stream()
				.anyMatch(other -> other != client.player && other.getId() >= 0 && !Targets.isFriend(other) && other.distanceTo(client.player) < range.get());
		if ((low || stranger || pop) && !client.player.isCreative() && pause <= 0) {
			String why = stranger ? "Ein Fremder ist in der Nähe" : pop ? "Ein Totem wurde verbraucht" : "Du hast wenig Leben";
			if (action.index() > 0) {
				pause = 200;
				Toasts.error(name(), why);
				SoundFx.play("hit.bell", 0.8F, 0.6F);
				String text = command.get().trim();
				if (action.index() == 1 && !text.isEmpty()) {
					client.player.connection.sendCommand(text.startsWith("/") ? text.substring(1) : text);
				}
				return;
			}
			// Switch off first, otherwise rejoining would throw you out again.
			setEnabled(false);
			client.getConnection().getConnection().disconnect(Component.literal(stranger ? "AutoDisconnect: ein Fremder war in der Nähe" : "AutoDisconnect: wenig Leben"));
		}
	}
}
