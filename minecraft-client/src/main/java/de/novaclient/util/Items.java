package de.novaclient.util;

import java.util.function.ToDoubleFunction;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.Equippable;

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

	/** How well a piece of armor protects: its points, its toughness and its enchantments. */
	public static double armor(ItemStack stack) {
		Equippable wearable = stack.get(DataComponents.EQUIPPABLE);
		if (wearable == null) {
			return 0;
		}
		ItemAttributeModifiers modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
		double points = modifiers.compute(Attributes.ARMOR, 0, wearable.slot()) + modifiers.compute(Attributes.ARMOR_TOUGHNESS, 0, wearable.slot()) * 0.5;
		for (var enchantment : stack.getEnchantments().entrySet()) {
			points += enchantment.getIntValue() * 0.6;
		}
		return points;
	}
}
