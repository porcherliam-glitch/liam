package de.novaclient.util;

import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;

/** Changes between elytra and chestplate. */
public final class ElytraSwap {
	private ElytraSwap() {
	}

	public static boolean wearsElytra(Minecraft client) {
		return client.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
	}

	/** Returns false if there is nothing to change to. */
	public static boolean toggle(Minecraft client) {
		if (!Hotbar.canSort(client)) {
			return false;
		}
		boolean elytra = wearsElytra(client);
		int slot = Hotbar.findAnywhere(client, stack -> elytra ? stack.is(ItemTags.CHEST_ARMOR) : stack.is(Items.ELYTRA));
		if (slot < 0) {
			return false;
		}
		// Pick up, put on (slot 6 of the inventory screen is the chest), put the old one back
		int from = Hotbar.menuSlot(slot);
		Hotbar.click(client, from, 0, ClickType.PICKUP);
		Hotbar.click(client, 6, 0, ClickType.PICKUP);
		Hotbar.click(client, from, 0, ClickType.PICKUP);
		return true;
	}
}
