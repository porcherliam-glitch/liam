package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.util.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;

public final class AutoTotemModule extends Module {
	private int cooldown;

	public AutoTotemModule() {
		super("auto_totem", "AutoTotem", Category.COMBAT, "Legt immer ein Totem in die zweite Hand.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (cooldown > 0) {
			cooldown--;
			return;
		}
		if (client.player.getOffhandItem().is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING) || !Items.canUseInventory(client)) {
			return;
		}
		Inventory inventory = client.player.getInventory();
		for (int slot = 0; slot < 36; slot++) {
			if (inventory.getItem(slot).is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)) {
				// Swap with the offhand (button 40).
				Items.click(client, Items.menuSlot(slot), Inventory.SLOT_OFFHAND, ClickType.SWAP);
				cooldown = 5;
				return;
			}
		}
	}
}
