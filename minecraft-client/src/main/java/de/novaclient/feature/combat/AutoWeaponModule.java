package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.phys.EntityHitResult;

public final class AutoWeaponModule extends Module {
	private final ModeSetting prefer = mode("prefer", "Welche Waffe", "Meister Schaden", "Immer Schwert", "Immer Axt");
	private final BoolSetting mace = bool("mace", "Im Fallen den Streitkolben", true);
	private final BoolSetting spare = bool("spare", "Fast kaputte Waffen schonen", true);
	private final BoolSetting back = bool("back", "Danach zurückwechseln", false);
	private final NumberSetting hold = number("hold", "Zurück nach (Ticks)", 12, 2, 60, 1);
	private int previous = -1;
	private int wait;

	public AutoWeaponModule() {
		super("auto_weapon", "AutoWeapon", Category.COMBAT, "Nimmt beim Angriff die stärkste Waffe.");
		hold.showIf(back::on);
	}

	@Override
	public void onTick(Minecraft client) {
		boolean attacking = client.screen == null && client.options.keyAttack.isDown() && client.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity;
		if (!attacking) {
			if (previous >= 0 && --wait <= 0) {
				if (back.on()) {
					Hotbar.select(client, previous);
				}
				previous = -1;
			}
			return;
		}
		wait = hold.asInt();
		int slot = de.novaclient.util.Items.bestHotbarSlot(client, stack -> damage(client, stack));
		int selected = client.player.getInventory().getSelectedSlot();
		if (slot >= 0 && slot != selected) {
			previous = previous < 0 ? selected : previous;
			Hotbar.select(client, slot);
		}
	}

	private double damage(Minecraft client, ItemStack stack) {
		if (!stack.has(DataComponents.WEAPON) || spare.on() && stack.isDamageableItem() && stack.getMaxDamage() - stack.getDamageValue() < 5) {
			return 0;
		}
		double damage = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).compute(Attributes.ATTACK_DAMAGE, 1, EquipmentSlot.MAINHAND);
		if (mace.on() && stack.is(Items.MACE) && client.player.fallDistance > 1.5) {
			return damage + 500;
		}
		return damage + (prefer.index() == 1 && stack.is(ItemTags.SWORDS) || prefer.index() == 2 && stack.is(ItemTags.AXES) ? 100 : 0);
	}
}
