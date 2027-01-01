package de.novaclient.feature.player;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;

public final class RefillModule extends Module {
	private final NumberSetting below = number("below", "Auffüllen unter", 8, 1, 32, 1);
	private int wait;

	public RefillModule() {
		super("refill", "Refill", Category.PLAYER, "Füllt fast leere Stapel in der Hotbar aus dem Inventar auf.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (--wait > 0 || client.screen != null || !Hotbar.canSort(client)) {
			return;
		}
		Inventory inventory = client.player.getInventory();
		for (int slot = 0; slot < 9; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.isEmpty() || stack.getMaxStackSize() == 1 || stack.getCount() >= Math.min(below.asInt(), stack.getMaxStackSize())) {
				continue;
			}
			for (int from = 9; from < 36; from++) {
				ItemStack more = inventory.getItem(from);
				if (more.getCount() > stack.getCount() && ItemStack.isSameItemSameComponents(stack, more)) {
					Hotbar.click(client, from, slot, ClickType.SWAP);
					wait = 4;
					return;
				}
			}
		}
	}
}
