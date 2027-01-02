package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

public final class AutoXpModule extends Module {
	private final NumberSetting delay = number("delay", "Pause (Ticks)", 1, 0, 10, 1);
	private final BoolSetting onlyDamaged = bool("only_damaged", "Nur wenn Rüstung beschädigt ist", true);
	private final NumberSetting until = number("until", "Reparieren bis Haltbarkeit (%)", 95, 10, 100, 5);
	private final BoolSetting mending = bool("mending", "Nur für Teile mit Reparatur-Verzauberung", true);
	private final NumberSetting perThrow = number("per_throw", "Flaschen auf einmal", 1, 1, 6, 1);
	private final BoolSetting hand = bool("hand", "Auch Waffe und Schild", false);
	private final ModeSetting when = mode("when", "Wann", "Immer", "Beim Schleichen", "Solange du Rechtsklick hältst");
	private int wait;

	public AutoXpModule() {
		super("auto_xp", "Auto XP", Category.COMBAT, "Wirft Erfahrungsflaschen unter dich, um Rüstung zu reparieren.");
		until.showIf(onlyDamaged::on);
		hand.showIf(onlyDamaged::on);
		mending.showIf(onlyDamaged::on);
	}

	@Override
	public void onTick(Minecraft client) {
		if (--wait > 0 || client.screen != null || when.index() == 1 && !client.player.isShiftKeyDown() || when.index() == 2 && !client.options.keyUse.isDown() || onlyDamaged.on() && !isDamaged(client)) {
			return;
		}
		int slot = Hotbar.find(client, stack -> stack.is(Items.EXPERIENCE_BOTTLE));
		if (slot >= 0) {
			for (int i = 0; i < perThrow.asInt() && client.player.getInventory().getItem(slot).is(Items.EXPERIENCE_BOTTLE); i++) {
				Hotbar.useLooking(client, slot, client.player.getYRot(), 90);
			}
			wait = delay.asInt() + 1;
		}
	}

	private boolean isDamaged(Minecraft client) {
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			ItemStack stack = client.player.getItemBySlot(slot);
			if ((slot.isArmor() || hand.on()) && stack.isDamaged() && (!mending.on() || stack.getEnchantments().entrySet().stream().anyMatch(entry -> entry.getKey().is(Enchantments.MENDING))) && (1 - stack.getDamageValue() / (double) stack.getMaxDamage()) * 100 < until.get()) {
				return true;
			}
		}
		return false;
	}
}
