package de.novaclient.feature.player;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Containers;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;

/** Takes only the good things out of a chest, and at once. */
public final class AutoSnatchModule extends Module {
	private final TextSetting more = text("more", "Auch diese Items", "", "zum Beispiel emerald, cake");
	private final BoolSetting menus = bool("menus", "Menüs von Servern in Ruhe lassen", true);
	private final BoolSetting better = bool("better", "Rüstung nur, wenn sie besser ist als deine", false);
	private final BoolSetting report = bool("report", "Melden, was du bekommen hast", true);
	private final Map<String, Integer> got = new LinkedHashMap<>();
	private final NumberSetting perTick = number("per_tick", "Stapel pro Tick", 2, 1, 10, 1);

	public AutoSnatchModule() {
		super("auto_snatch", "Auto Snatch", Category.PLAYER, "Schnappt sich aus Kisten sofort alles Wertvolle, lässt Server-Menüs in Ruhe und meldet die Beute.");
	}

	private boolean isValuable(ItemStack stack) {
		String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
		return name.contains("diamond") || name.contains("netherite") || name.contains("shulker") || name.contains("golden_apple") || name.contains("spawner")
				|| stack.is(Items.TOTEM_OF_UNDYING) || stack.is(Items.ELYTRA) || stack.is(Items.END_CRYSTAL) || stack.is(Items.ENDER_PEARL) || stack.is(Items.ANCIENT_DEBRIS)
				|| stack.is(Items.MACE) || stack.is(Items.TRIDENT) || stack.is(Items.ENCHANTED_BOOK) || stack.is(Items.BEACON)
				|| Arrays.stream(more.get().split(",")).anyMatch(part -> !part.isBlank() && name.equals(part.trim()));
	}

	private static boolean isWorse(Minecraft client, ItemStack stack) {
		Equippable wearable = stack.get(DataComponents.EQUIPPABLE);
		return wearable != null && wearable.slot().isArmor() && !stack.is(Items.ELYTRA)
				&& de.novaclient.util.Items.armor(stack) <= de.novaclient.util.Items.armor(client.player.getItemBySlot(wearable.slot()));
	}

	@Override
	public void onTick(Minecraft client) {
		AbstractContainerMenu menu = client.player.containerMenu;
		if (!(menu instanceof ChestMenu) && !(menu instanceof ShulkerBoxMenu)) {
			if (!got.isEmpty() && report.on()) {
				Toasts.success(name(), got.entrySet().stream().limit(3).map(entry -> entry.getValue() + "x " + entry.getKey()).collect(Collectors.joining(", ")) + (got.size() > 3 ? " und mehr" : ""));
			}
			got.clear();
			return;
		}
		if (menus.on() && Containers.isMenu(client)) {
			return;
		}
		int taken = 0;
		for (Slot slot : menu.slots) {
			if (slot.container != client.player.getInventory() && slot.hasItem() && isValuable(slot.getItem()) && (!better.on() || !isWorse(client, slot.getItem())) && client.player.getInventory().getFreeSlot() >= 0) {
				got.merge(slot.getItem().getHoverName().getString(), slot.getItem().getCount(), Integer::sum);
				Hotbar.click(client, slot.index, 0, ClickType.QUICK_MOVE);
				if (++taken >= perTick.asInt()) {
					return;
				}
			}
		}
	}
}
