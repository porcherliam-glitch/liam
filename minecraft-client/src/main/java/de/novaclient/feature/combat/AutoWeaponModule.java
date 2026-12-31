package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.util.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.phys.EntityHitResult;

public final class AutoWeaponModule extends Module {
	public AutoWeaponModule() {
		super("auto_weapon", "AutoWeapon", Category.COMBAT, "Nimmt beim Angriff die stärkste Waffe.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null || !client.options.keyAttack.isDown()
				|| !(client.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity)) {
			return;
		}
		int slot = Items.bestHotbarSlot(client, AutoWeaponModule::damage);
		if (slot >= 0) {
			client.player.getInventory().setSelectedSlot(slot);
		}
	}

	private static double damage(ItemStack stack) {
		if (!stack.has(DataComponents.WEAPON)) {
			return 0;
		}
		return stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
				.compute(Attributes.ATTACK_DAMAGE, 1, EquipmentSlot.MAINHAND);
	}
}
