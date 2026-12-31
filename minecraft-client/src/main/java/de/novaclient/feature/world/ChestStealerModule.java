package de.novaclient.feature.world;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ShulkerBoxMenu;

public final class ChestStealerModule extends Module {
	private final NumberSetting delay = number("delay", "Pause (Ticks)", 2, 0, 20, 1);
	private final BoolSetting close = bool("close", "Kiste danach schließen", true);
	private int cooldown;
	private boolean tookSomething;

	public ChestStealerModule() {
		super("chest_stealer", "ChestStealer", Category.WORLD, "Räumt geöffnete Kisten leer.");
	}

	@Override
	public void onTick(Minecraft client) {
		AbstractContainerMenu menu = client.player.containerMenu;
		int size;
		if (menu instanceof ChestMenu chest) {
			size = chest.getRowCount() * 9;
		} else if (menu instanceof ShulkerBoxMenu) {
			size = 27;
		} else {
			cooldown = delay.asInt();
			tookSomething = false;
			return;
		}
		if (cooldown > 0) {
			cooldown--;
			return;
		}
		for (int slot = 0; slot < size; slot++) {
			if (menu.getSlot(slot).hasItem() && client.player.getInventory().getFreeSlot() >= 0) {
				Items.click(client, slot, 0, ClickType.QUICK_MOVE);
				tookSomething = true;
				cooldown = delay.asInt();
				return;
			}
		}
		if (close.on() && tookSomething) {
			client.player.closeContainer();
		}
	}
}
