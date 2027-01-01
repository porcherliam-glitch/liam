package de.novaclient.feature.bot;

import java.util.HashSet;
import java.util.Set;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MerchantMenu;

/** Repeats one offer until the villager or you have nothing left. */
public final class VillagerTraderModule extends Module {
	private final NumberSetting offer = number("offer", "Angebot Nummer", 1, 1, 12, 1);
	private final NumberSetting delay = number("delay", "Pause (Ticks)", 2, 1, 20, 1);
	private final BoolSetting open = bool("open", "Dorfbewohner selbst ansprechen", false);
	private final Set<Integer> visited = new HashSet<>();
	private int wait;
	private boolean chosen;

	public VillagerTraderModule() {
		super("villager_trader", "Villager Trader", Category.BOTS, "Tauscht mit Dorfbewohnern immer wieder dasselbe Angebot.");
	}

	@Override
	protected void onEnable(Minecraft client) {
		visited.clear();
	}

	@Override
	public void onTick(Minecraft client) {
		if (--wait > 0) {
			return;
		}
		wait = delay.asInt();
		if (!(client.player.containerMenu instanceof MerchantMenu menu)) {
			chosen = false;
			if (open.on() && client.screen == null) {
				for (Entity entity : client.level.entitiesForRendering()) {
					if (entity instanceof Villager && !visited.contains(entity.getId()) && Targets.reachDistance(client.player, entity) < 3) {
						visited.add(entity.getId());
						client.gameMode.interact(client.player, entity, InteractionHand.MAIN_HAND);
						wait = 15;
						return;
					}
				}
			}
			return;
		}
		int index = offer.asInt() - 1;
		if (menu.getOffers().size() <= index) {
			// The offers arrive a moment after the window.
			if (!menu.getOffers().isEmpty()) {
				close(client, "So viele Angebote gibt es hier nicht");
			}
			return;
		}
		if (menu.getSlot(2).hasItem()) {
			Hotbar.click(client, 2, 0, ClickType.QUICK_MOVE);
			chosen = false;
			return;
		}
		if (menu.getOffers().get(index).isOutOfStock()) {
			close(client, "Angebot ist ausverkauft");
			return;
		}
		if (chosen) {
			close(client, "Zutaten sind aufgebraucht");
			return;
		}
		menu.setSelectionHint(index);
		menu.tryMoveItems(index);
		client.player.connection.send(new ServerboundSelectTradePacket(index));
		chosen = true;
		wait = Math.max(3, delay.asInt());
	}

	private void close(Minecraft client, String why) {
		client.player.closeContainer();
		Toasts.success(name(), why);
		chosen = false;
	}
}
