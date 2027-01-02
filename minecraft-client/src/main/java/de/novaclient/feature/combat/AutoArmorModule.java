package de.novaclient.feature.combat;

import de.novaclient.fx.Combat;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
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
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;

public final class AutoArmorModule extends Module {
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private final NumberSetting delay = number("delay", "Pause (Ticks)", 4, 1, 20, 1);
	private final BoolSetting elytra = bool("elytra", "Elytra anbehalten", true);
	private final ModeSetting against = mode("against", "Schutz vor allem gegen", "Alles", "Explosionen", "Pfeile", "Feuer");
	private final BoolSetting gold = bool("gold", "Im Nether Goldstiefel tragen (Piglins greifen nicht an)", false);
	private final BoolSetting curse = bool("curse", "Keine Rüstung mit Fluch der Bindung", true);
	private final BoolSetting spare = bool("spare", "Fast kaputte Rüstung ausziehen", false);
	private final NumberSetting calm = number("calm", "Nicht im Kampf (Pause in Ticks)", 0, 0, 100, 5);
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
		if (client.screen != null || !Items.canUseInventory(client) || calm.asInt() > 0 && Combat.target() != null) {
			return;
		}
		Inventory inventory = client.player.getInventory();
		for (int i = 0; i < SLOTS.length; i++) {
			EquipmentSlot slot = SLOTS[i];
			ItemStack worn = client.player.getItemBySlot(slot);
			if (elytra.on() && worn.is(net.minecraft.world.item.Items.ELYTRA)) {
				continue;
			}
			int best = -1;
			double bestScore = score(worn, slot);
			for (int index = 0; index < 36; index++) {
				double value = score(inventory.getItem(index), slot);
				if (value > bestScore) {
					best = index;
					bestScore = value;
				}
			}
			if (best < 0 || isBound(worn)) {
				continue;
			}
			// Straight from one place to the other, so that you never stand there without armor.
			if (best < 9) {
				Items.click(client, 5 + i, best, ClickType.SWAP);
			} else {
				Items.click(client, Items.menuSlot(best), 0, ClickType.PICKUP);
				Items.click(client, 5 + i, 0, ClickType.PICKUP);
				if (!worn.isEmpty()) {
					Items.click(client, Items.menuSlot(best), 0, ClickType.PICKUP);
				}
			}
			cooldown = delay.asInt();
			return;
		}
	}

	/** Armor points plus a little for toughness; 0 if the item does not fit the slot. */
	private double score(ItemStack stack, EquipmentSlot slot) {
		Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
		if (equippable == null || equippable.slot() != slot) {
			return 0;
		}
		ItemAttributeModifiers modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
		double enchanted = 0;
		for (var entry : stack.getEnchantments().entrySet()) {
			if (entry.getKey().is(Enchantments.BINDING_CURSE) && curse.on()) {
				return 0;
			}
			boolean special = against.index() == 1 && entry.getKey().is(Enchantments.BLAST_PROTECTION) || against.index() == 2 && entry.getKey().is(Enchantments.PROJECTILE_PROTECTION)
					|| against.index() == 3 && entry.getKey().is(Enchantments.FIRE_PROTECTION);
			enchanted += entry.getIntValue() * (special ? 1.5 : entry.getKey().is(Enchantments.PROTECTION) ? 0.8 : 0.05);
		}
		boolean broken = spare.on() && stack.isDamageableItem() && stack.getMaxDamage() - stack.getDamageValue() < 15;
		double value = modifiers.compute(Attributes.ARMOR, 0, slot) + 0.1 * modifiers.compute(Attributes.ARMOR_TOUGHNESS, 0, slot) + enchanted;
		if (gold.on() && slot == EquipmentSlot.FEET && Minecraft.getInstance().level.dimension() == Level.NETHER && stack.is(net.minecraft.world.item.Items.GOLDEN_BOOTS)) {
			value += 100;
		}
		return broken ? value * 0.01 : value;
	}

	/** A cursed piece cannot be taken off. */
	private static boolean isBound(ItemStack stack) {
		return stack.getEnchantments().entrySet().stream().anyMatch(entry -> entry.getKey().is(Enchantments.BINDING_CURSE));
	}
}
