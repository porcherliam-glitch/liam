package de.novaclient.feature.player;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;

public final class RefillModule extends Module {
	private final NumberSetting below = number("below", "Auffüllen unter", 8, 1, 32, 1);
	private final NumberSetting pause = number("pause", "Pause (Ticks)", 4, 1, 40, 1);
	private final BoolSetting empty = bool("empty", "Leere Plätze wieder mit demselben Item füllen", true);
	private final BoolSetting offhand = bool("offhand", "Auch die zweite Hand auffüllen", true);
	private final BoolSetting warn = bool("warn", "Melden, wenn etwas ganz aufgebraucht ist", false);
	private final BoolSetting standing = bool("standing", "Nur im Stehen", false);
	private final ItemStack[] last = new ItemStack[9];
	private int wait;

	public RefillModule() {
		super("refill", "Refill", Category.PLAYER, "Füllt fast leere Stapel in der Hotbar aus dem Inventar auf.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (--wait > 0 || client.screen != null || !Hotbar.canSort(client) || standing.on() && client.player.getDeltaMovement().horizontalDistance() > 0.01) {
			return;
		}
		Inventory inventory = client.player.getInventory();
		ItemStack other = client.player.getOffhandItem();
		if (offhand.on() && !other.isEmpty() && other.getMaxStackSize() > 1 && other.getCount() < Math.min(below.asInt(), other.getMaxStackSize())) {
			for (int from = 0; from < 36; from++) {
				ItemStack found = inventory.getItem(from);
				if (found.getCount() > other.getCount() && ItemStack.isSameItemSameComponents(other, found)) {
					// Button 40 is the other hand.
					Hotbar.click(client, Hotbar.menuSlot(from), 40, ClickType.SWAP);
					wait = pause.asInt();
					return;
				}
			}
		}
		for (int slot = 0; slot < 9; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.isEmpty() && empty.on() && last[slot] != null) {
				// Used up: the next stack of the same kind takes its place.
				for (int from = 9; from < 36; from++) {
					if (ItemStack.isSameItemSameComponents(last[slot], inventory.getItem(from))) {
						Hotbar.click(client, from, slot, ClickType.SWAP);
						last[slot] = null;
						wait = pause.asInt();
						return;
					}
				}
			}
			if (stack.isEmpty() && warn.on() && last[slot] != null) {
				Toasts.error(name(), last[slot].getHoverName().getString() + " ist aufgebraucht");
			}
			last[slot] = stack.isEmpty() || stack.getMaxStackSize() == 1 ? null : stack.copy();
			if (stack.isEmpty() || stack.getMaxStackSize() == 1 || stack.getCount() >= Math.min(below.asInt(), stack.getMaxStackSize())) {
				continue;
			}
			for (int from = 9; from < 36; from++) {
				ItemStack more = inventory.getItem(from);
				if (more.getCount() > stack.getCount() && ItemStack.isSameItemSameComponents(stack, more)) {
					Hotbar.click(client, from, slot, ClickType.SWAP);
					wait = pause.asInt();
					return;
				}
			}
		}
	}
}
