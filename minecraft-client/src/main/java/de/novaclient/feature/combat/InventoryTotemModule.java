package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;

/** While the inventory is open: totems go to the other hand and into the hotbar. */
public final class InventoryTotemModule extends Module {
	private final NumberSetting slot = number("slot", "Platz in der Hotbar", 9, 1, 9, 1);
	private final NumberSetting delay = number("delay", "Pause (Ticks)", 1, 0, 10, 1);
	private final BoolSetting close = bool("close", "Inventar danach von selbst schließen", false);
	private boolean moved;
	private int wait;

	public InventoryTotemModule() {
		super("inventory_totem", "Auto Inventory Totem", Category.COMBAT, "Inventar öffnen genügt: Totems kommen in zweite Hand und Hotbar.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (!(client.screen instanceof InventoryScreen)) {
			moved = false;
			return;
		}
		if (--wait > 0 || !Hotbar.canSort(client)) {
			return;
		}
		int from = -1;
		for (int i = 9; i < 36; i++) {
			if (client.player.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING)) {
				from = i;
				break;
			}
		}
		boolean ready = client.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING) && client.player.getInventory().getItem(slot.asInt() - 1).is(Items.TOTEM_OF_UNDYING);
		if (from < 0 || ready) {
			if (moved && close.on()) {
				client.player.closeContainer();
			}
			moved = false;
			return;
		}
		moved = true;
		if (!client.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
			Hotbar.click(client, from, Inventory.SLOT_OFFHAND, ClickType.SWAP);
		} else if (!client.player.getInventory().getItem(slot.asInt() - 1).is(Items.TOTEM_OF_UNDYING)) {
			Hotbar.swap(client, from, slot.asInt() - 1);
		}
		wait = delay.asInt() + 1;
	}
}
