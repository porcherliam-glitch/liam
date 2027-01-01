package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;

public final class AutoTotemModule extends Module {
	private final ModeSetting when = mode("when", "Wann", "Immer", "Unter Leben", "Im Fallen oder unter Leben");
	private final NumberSetting health = number("health", "Unter Leben", 10, 1, 19, 1);
	private final NumberSetting delay = number("delay", "Pause (Ticks)", 1, 0, 20, 1);
	private final BoolSetting hotbar = bool("hotbar", "Ersatz in der Hotbar bereithalten", false);
	private final NumberSetting slot = number("slot", "Platz in der Hotbar", 9, 1, 9, 1);
	private final BoolSetting warn = bool("warn", "Warnen, wenn keins mehr da ist", true);
	private int cooldown;
	private boolean warned;

	public AutoTotemModule() {
		super("auto_totem", "AutoTotem", Category.COMBAT, "Legt immer ein Totem in die zweite Hand.");
		health.showIf(() -> when.index() > 0);
		slot.showIf(hotbar::on);
	}

	@Override
	public void onTick(Minecraft client) {
		if (--cooldown > 0 || !Hotbar.canSort(client)) {
			return;
		}
		boolean low = client.player.getHealth() + client.player.getAbsorptionAmount() <= health.get();
		if (when.index() == 1 && !low || when.index() == 2 && !low && client.player.fallDistance < 5) {
			return;
		}
		boolean has = client.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
		int from = -1;
		for (int i = 0; i < 36; i++) {
			boolean spare = hotbar.on() && i == slot.asInt() - 1;
			if (!(has && spare) && client.player.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING) && (from < 0 || from == slot.asInt() - 1)) {
				from = i;
			}
		}
		if (!has && from >= 0) {
			// Swap with the offhand (button 40).
			Hotbar.click(client, Hotbar.menuSlot(from), Inventory.SLOT_OFFHAND, ClickType.SWAP);
			cooldown = delay.asInt() + 1;
			warned = false;
		} else if (has && hotbar.on() && from >= 0 && !client.player.getInventory().getItem(slot.asInt() - 1).is(Items.TOTEM_OF_UNDYING)) {
			Hotbar.swap(client, from, slot.asInt() - 1);
			cooldown = delay.asInt() + 1;
		} else if (!has && warn.on() && !warned) {
			warned = true;
			Toasts.error(name(), "Kein Totem mehr im Inventar");
		}
	}
}
