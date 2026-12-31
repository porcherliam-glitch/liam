package de.liamclient.util;

import java.util.function.ToDoubleFunction;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;

/** Small helpers around the player inventory. */
public final class Items {
	private Items() {
	}

	/** Hotbar slot (0-8) with the highest score above zero, or -1. */
	public static int bestHotbarSlot(Minecraft client, ToDoubleFunction<ItemStack> score) {
		Inventory inventory = client.player.getInventory();
		int best = -1;
		double bestScore = 0;
		for (int slot = 0; slot < 9; slot++) {
			double value = score.applyAsDouble(inventory.getItem(slot));
			if (value > bestScore) {
				best = slot;
				bestScore = value;
			}
		}
		return best;
	}

	/** Position of an inventory index in the player's own inventory screen. */
	public static int menuSlot(int inventoryIndex) {
		return inventoryIndex < 9 ? 36 + inventoryIndex : inventoryIndex;
	}

	/** True while no chest or other container is open, so our own inventory can be clicked. */
	public static boolean canUseInventory(Minecraft client) {
		return client.player.containerMenu == client.player.inventoryMenu && client.player.containerMenu.getCarried().isEmpty();
	}

	public static void click(Minecraft client, int menuSlot, int button, ClickType type) {
		client.gameMode.handleInventoryMouseClick(client.player.containerMenu.containerId, menuSlot, button, type, client.player);
	}
}
