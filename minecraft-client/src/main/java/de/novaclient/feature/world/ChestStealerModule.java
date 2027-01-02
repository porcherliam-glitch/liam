package de.novaclient.feature.world;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.RangeSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;

public final class ChestStealerModule extends Module {
	private final RangeSetting delay = range("delay", "Pause (Ticks)", 1, 2, 0, 20, 1);
	private final ModeSetting order = mode("order", "Reihenfolge", "Der Reihe nach", "Zufällig", "Wertvolles zuerst");
	private final ModeSetting filter = mode("filter", "Was nehmen", "Alles", "Nur diese Items", "Alles außer diesen");
	private final TextSetting items = text("items", "Items", "", "zum Beispiel diamond, golden_apple");
	private final BoolSetting menus = bool("menus", "Menüs von Servern in Ruhe lassen", true);
	private final BoolSetting junk = bool("junk", "Plunder liegen lassen (Samen, Knochen, Faulfleisch ...)", false);
	private final BoolSetting better = bool("better", "Nur Rüstung und Werkzeug, das besser als deines ist", false);
	private final BoolSetting report = bool("report", "Melden, wie viel du genommen hast", true);
	private final BoolSetting close = bool("close", "Kiste danach schließen", true);
	private static final Set<String> JUNK = Set.of("rotten_flesh", "bone", "string", "spider_eye", "wheat_seeds", "beetroot_seeds", "pumpkin_seeds", "melon_seeds", "gunpowder", "stick", "poisonous_potato", "dirt", "cobblestone",
			"gravel", "sand", "flint", "feather", "leather", "glass_bottle", "bowl", "wooden_sword", "stone_sword", "wooden_pickaxe", "wooden_hoe");
	private int taken;
	private int cooldown;
	private boolean tookSomething;

	public ChestStealerModule() {
		super("chest_stealer", "ChestStealer", Category.WORLD, "Räumt geöffnete Kisten leer, ohne in Server-Menüs zu klicken, auf Wunsch nur das Gute.");
		items.showIf(() -> filter.index() > 0);
	}

	/** Real chests have names of the game, menus of servers have their own. */
	private static boolean isMenu(Minecraft client) {
		return client.screen != null && !(client.screen.getTitle().getContents() instanceof TranslatableContents words && words.getKey().startsWith("container."));
	}

	/** False for armor and tools that are not better than what you have. */
	private static boolean isUseful(Minecraft client, ItemStack stack) {
		Equippable wearable = stack.get(DataComponents.EQUIPPABLE);
		if (wearable != null && wearable.slot().isArmor()) {
			return Items.armor(stack) > Items.armor(client.player.getItemBySlot(wearable.slot()));
		}
		if (!stack.isDamageableItem() || stack.getMaxDamage() == 0) {
			return true;
		}
		String kind = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().replaceAll("^.*_", "");
		for (ItemStack mine : client.player.getInventory()) {
			if (BuiltInRegistries.ITEM.getKey(mine.getItem()).getPath().endsWith(kind) && mine.getMaxDamage() >= stack.getMaxDamage()) {
				return false;
			}
		}
		return true;
	}

	private boolean fits(ItemStack stack) {
		if (junk.on() && JUNK.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()) || better.on() && !isUseful(Minecraft.getInstance(), stack)) {
			return false;
		}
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
			if (taken > 0 && report.on()) {
				Toasts.success(name(), taken == 1 ? "Ein Stapel genommen" : taken + " Stapel genommen");
			}
			taken = 0;
			cooldown = delay.randomInt();
			tookSomething = false;
			return;
		}
		if (menus.on() && isMenu(client)) {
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
				taken++;
				cooldown = delay.randomInt();
				return;
			}
		}
		if (close.on() && tookSomething) {
			client.player.closeContainer();
		}
	}
}
