package de.novaclient.feature.world;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.RangeSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.util.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.item.ItemStack;

public final class ChestStealerModule extends Module {
	private final RangeSetting delay = range("delay", "Pause (Ticks)", 1, 2, 0, 20, 1);
	private final ModeSetting order = mode("order", "Reihenfolge", "Der Reihe nach", "Zufällig", "Wertvolles zuerst");
	private final ModeSetting filter = mode("filter", "Was nehmen", "Alles", "Nur diese Items", "Alles außer diesen");
	private final TextSetting items = text("items", "Items", "", "zum Beispiel diamond, golden_apple");
	private final BoolSetting close = bool("close", "Kiste danach schließen", true);
	private int cooldown;
	private boolean tookSomething;

	public ChestStealerModule() {
		super("chest_stealer", "ChestStealer", Category.WORLD, "Räumt geöffnete Kisten leer.");
		items.showIf(() -> filter.index() > 0);
	}

	private boolean fits(ItemStack stack) {
		if (filter.index() == 0) {
			return true;
		}
		String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
		boolean listed = Arrays.stream(items.get().split(",")).anyMatch(part -> name.equals(part.trim()));
		return listed == (filter.index() == 1);
	}

	private List<Integer> order(AbstractContainerMenu menu, int size) {
		List<Integer> slots = new ArrayList<>();
		for (int slot = 0; slot < size; slot++) {
			if (menu.getSlot(slot).hasItem() && fits(menu.getSlot(slot).getItem())) {
				slots.add(slot);
			}
		}
		if (order.index() == 1) {
			Collections.shuffle(slots);
		} else if (order.index() == 2) {
			slots.sort(Comparator.comparingInt(slot -> -menu.getSlot(slot).getItem().getRarity().ordinal()));
		}
		return slots;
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
			cooldown = delay.randomInt();
			tookSomething = false;
			return;
		}
		if (cooldown > 0) {
			cooldown--;
			return;
		}
		for (int slot : order(menu, size)) {
			if (client.player.getInventory().getFreeSlot() >= 0) {
				Items.click(client, slot, 0, ClickType.QUICK_MOVE);
				tookSomething = true;
				cooldown = delay.randomInt();
				return;
			}
		}
		if (close.on() && tookSomething) {
			client.player.closeContainer();
		}
	}
}
