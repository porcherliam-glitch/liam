package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.Equippable;

public final class AutoArmorModule extends Module {
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private final NumberSetting delay = number("delay", "Pause (Ticks)", 4, 1, 20, 1);
	private int cooldown;

	public AutoArmorModule() {
		super("auto_armor", "AutoArmor", Category.COMBAT, "Zieht automatisch die beste Rüstung an.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (cooldown > 0) {
			cooldown--;
			return;
		}
		if (client.screen != null || !Items.canUseInventory(client)) {
			return;
		}
		Inventory inventory = client.player.getInventory();
		for (int i = 0; i < SLOTS.length; i++) {
			EquipmentSlot slot = SLOTS[i];
			ItemStack worn = client.player.getItemBySlot(slot);
			int best = -1;
			double bestScore = score(worn, slot);
			for (int index = 0; index < 36; index++) {
				double value = score(inventory.getItem(index), slot);
				if (value > bestScore) {
					best = index;
					bestScore = value;
				}
			}
			if (best < 0) {
				continue;
			}
			// Armor slots 5-8 of the inventory screen: take the old piece off first.
			if (!worn.isEmpty()) {
				if (inventory.getFreeSlot() < 0) {
					continue;
				}
				Items.click(client, 5 + i, 0, ClickType.QUICK_MOVE);
			} else {
				Items.click(client, Items.menuSlot(best), 0, ClickType.QUICK_MOVE);
			}
			cooldown = delay.asInt();
			return;
		}
	}

	/** Armor points plus a little for toughness; 0 if the item does not fit the slot. */
	private static double score(ItemStack stack, EquipmentSlot slot) {
		Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
		if (equippable == null || equippable.slot() != slot) {
			return 0;
		}
		ItemAttributeModifiers modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
		return modifiers.compute(Attributes.ARMOR, 0, slot) + 0.1 * modifiers.compute(Attributes.ARMOR_TOUGHNESS, 0, slot);
	}
}
