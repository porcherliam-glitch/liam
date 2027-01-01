package de.novaclient.feature.bot;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Watches an auction house and clicks on cheap offers. */
public final class ItemBuyerModule extends Module {
	private static final Pattern PRICE = Pattern.compile("([0-9][0-9.,]*)\\s*([kKmMbB]?)");
	private static final Pattern CONFIRM = Pattern.compile("(?i).*(confirm|bestätig|kaufen|buy|accept|annehmen).*");
	private static final Pattern REFRESH = Pattern.compile("(?i).*(refresh|aktualisier|neu laden).*");

	private final boolean flip;
	private final TextSetting item = text("item", "Gesuchtes Item (Teil vom Namen)", "", "zum Beispiel elytra");
	private final TextSetting price = text("price", "Höchstens bezahlen", "", "zum Beispiel 50k oder 1.5m");
	private final BoolSetting refresh = bool("refresh", "Seite selbst neu laden", true);
	private final NumberSetting delay = number("delay", "Pause (Ticks)", 5, 2, 40, 1);
	private final NumberSetting markup;
	private int wait;
	private double paid;
	private Item bought;
	private int before;

	/** @param flip sells what it bought for more */
	public ItemBuyerModule(boolean flip) {
		super(flip ? "auction_flipper" : "item_buyer", flip ? "AutoAuctionFlipper" : "SpecialItemBuyer", Category.BOTS,
				flip ? "Kauft im Auktionshaus günstig ein und stellt es teurer wieder ein." : "Kauft im offenen Auktionshaus Angebote unter deinem Höchstpreis.");
		this.flip = flip;
		markup = flip ? number("markup", "Aufschlag beim Verkaufen (%)", 30, 5, 300, 5) : null;
	}

	/** "1.5m" and the like as a number, or -1. */
	public static double parse(String text) {
		Matcher matcher = PRICE.matcher(text);
		if (!matcher.find()) {
			return -1;
		}
		String digits = matcher.group(1);
		String unit = matcher.group(2).toLowerCase(Locale.ROOT);
		// With a unit a dot or comma separates decimals, without one it separates thousands.
		digits = unit.isEmpty() ? digits.replaceAll("[.,](?=\\d{3}(\\D|$))", "").replace(',', '.') : digits.replace(',', '.');
		digits = digits.replaceAll("\\.+$", "");
		try {
			return Double.parseDouble(digits) * switch (unit) {
				case "k" -> 1_000;
				case "m" -> 1_000_000;
				case "b" -> 1_000_000_000;
				default -> 1;
			};
		} catch (NumberFormatException exception) {
			return -1;
		}
	}

	private static double price(ItemStack stack) {
		var lore = stack.get(DataComponents.LORE);
		if (lore != null) {
			for (Component line : lore.lines()) {
				String text = line.getString();
				if (text.contains("$") || text.contains("€") || text.toLowerCase(Locale.ROOT).matches(".*(price|preis|kosten|cost).*")) {
					return parse(text);
				}
			}
		}
		return -1;
	}

	@Override
	public void onTick(Minecraft client) {
		if (--wait > 0) {
			return;
		}
		if (!(client.player.containerMenu instanceof ChestMenu menu)) {
			sell(client);
			return;
		}
		double limit = parse(price.get());
		String wanted = item.get().trim().toLowerCase(Locale.ROOT);
		if (wanted.isEmpty() || limit < 0) {
			return;
		}
		int size = menu.getRowCount() * 9;
		for (int index = 0; index < size; index++) {
			ItemStack stack = menu.getSlot(index).getItem();
			String name = stack.getHoverName().getString();
			if (!stack.isEmpty() && CONFIRM.matcher(name).matches()) {
				click(client, index);
				return;
			}
		}
		for (int index = 0; index < size; index++) {
			ItemStack stack = menu.getSlot(index).getItem();
			boolean fits = stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(wanted) || BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().contains(wanted);
			double cost = fits && !stack.isEmpty() ? price(stack) : -1;
			if (cost >= 0 && cost <= limit) {
				paid = cost;
				bought = stack.getItem();
				before = Hotbar.count(client, bought);
				click(client, index);
				return;
			}
		}
		for (int index = 0; index < size && refresh.on(); index++) {
			if (REFRESH.matcher(menu.getSlot(index).getItem().getHoverName().getString()).matches()) {
				click(client, index);
				wait = delay.asInt() * 4;
				return;
			}
		}
	}

	private void click(Minecraft client, int slot) {
		Hotbar.click(client, slot, 0, ClickType.PICKUP);
		wait = delay.asInt();
	}

	private void sell(Minecraft client) {
		if (bought == null || Hotbar.count(client, bought) <= before) {
			return;
		}
		Toasts.success(name(), new ItemStack(bought).getHoverName().getString() + " für " + Math.round(paid) + " gekauft");
		Item item = bought;
		bought = null;
		int slot = flip ? Hotbar.find(client, stack -> stack.is(item)) : -1;
		if (slot >= 0) {
			Hotbar.select(client, slot);
			client.player.connection.sendCommand("ah sell " + Math.round(paid * (1 + markup.get() / 100)));
			wait = 20;
		}
	}
}
