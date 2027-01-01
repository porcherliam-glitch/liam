package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;

public final class AutoXpModule extends Module {
	private final NumberSetting delay = number("delay", "Pause (Ticks)", 1, 0, 10, 1);
	private final BoolSetting onlyDamaged = bool("only_damaged", "Nur wenn Rüstung beschädigt ist", true);
	private int wait;

	public AutoXpModule() {
		super("auto_xp", "Auto XP", Category.COMBAT, "Wirft Erfahrungsflaschen unter dich, um Rüstung zu reparieren.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (--wait > 0 || client.screen != null || onlyDamaged.on() && !isDamaged(client)) {
			return;
		}
		int slot = Hotbar.find(client, stack -> stack.is(Items.EXPERIENCE_BOTTLE));
		if (slot >= 0) {
			Hotbar.useLooking(client, slot, client.player.getYRot(), 90);
			wait = delay.asInt() + 1;
		}
	}

	private static boolean isDamaged(Minecraft client) {
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			if (slot.isArmor() && client.player.getItemBySlot(slot).isDamaged()) {
				return true;
			}
		}
		return false;
	}
}
