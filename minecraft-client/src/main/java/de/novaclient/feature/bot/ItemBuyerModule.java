package de.novaclient.feature.bot;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import de.novaclient.fx.SoundFx;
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
	private static final Pattern NEXT = Pattern.compile("(?i).*(next page|nächste seite|weiter|next|seite vor).*");
	private static final Pattern REFRESH = Pattern.compile("(?i).*(refresh|aktualisier|neu laden).*");

	private final boolean flip;
	private final TextSetting item = text("item", "Gesuchtes Item (Teil vom Namen)", "", "zum Beispiel elytra");
	private final TextSetting price = text("price", "Höchstens bezahlen", "", "zum Beispiel 50k oder 1.5m");
	private final BoolSetting refresh = bool("refresh", "Seite selbst neu laden", true);
	private final NumberSetting delay = number("delay", "Pause (Ticks)", 5, 2, 40, 1);
	private final BoolSetting perPiece = bool("per_piece", "Preis gilt pro Stück", false);
	private final BoolSetting pages = bool("pages", "Auch die nächsten Seiten ansehen", true);
	private final NumberSetting most = number("most", "Höchstens so oft kaufen (0 = immer)", 0, 0, 100, 1);
	private final TextSetting open = text("open", "Auktionshaus selbst öffnen mit", "", "zum Beispiel /ah elytra");
	private final NumberSetting markup;
	private int page;
	private int buys;
	private double spent;
	private double earned;
	private int reopen;
	private int wait;
	private double paid;
	private Item bought;
	private int before;

	/** @param flip sells what it bought for more */
	public ItemBuyerModule(boolean flip) {
		super(flip ? "auction_flipper" : "item_buyer", flip ? "AutoAuctionFlipper" : "SpecialItemBuyer", Category.BOTS,
				flip ? "Kauft im Auktionshaus günstig ein, stellt es teurer wieder ein und rechnet den Gewinn aus." : "Kauft im Auktionshaus Angebote unter deinem Höchstpreis, auch auf den nächsten Seiten.");
		this.flip = flip;
		markup = flip ? number("markup", "Aufschlag beim Verkaufen (%)", 30, 5, 300, 5) : null;
	}

	@Override
	protected void onEnable(Minecraft client) {
		buys = 0;
		spent = 0;
		earned = 0;
		page = 0;
		reopen = 0;
	}

	@Override
	protected void onDisable(Minecraft client) {
		if (buys > 0) {
			Toasts.success(name(), buys + "-mal gekauft für " + amount(spent) + (flip ? ", erwarteter Gewinn " + amount(earned) : ""));
			buys = 0;
		}
	}

	private static String amount(double value) {
		return value >= 1_000_000 ? String.format(Locale.GERMANY, "%.1fM", value / 1_000_000) : value >= 10_000 ? String.format(Locale.GERMANY, "%.1fk", value / 1000) : String.valueOf(Math.round(value));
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
			if (!open.get().isBlank() && client.screen == null && bought == null && --reopen <= 0) {
				String text = open.get().trim();
				client.player.connection.sendCommand(text.startsWith("/") ? text.substring(1) : text);
				reopen = 100;
			}
			return;
		}
		reopen = 20;
		if (most.get() > 0 && buys >= most.asInt()) {
			client.player.closeContainer();
			setEnabled(false);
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
			double compared = perPiece.on() ? cost / Math.max(1, stack.getCount()) : cost;
			if (cost >= 0 && compared <= limit) {
				paid = cost;
				bought = stack.getItem();
				before = Hotbar.count(client, bought);
				click(client, index);
				return;
			}
		}
		for (int index = 0; index < size && pages.on() && page < 8; index++) {
			if (NEXT.matcher(menu.getSlot(index).getItem().getHoverName().getString()).matches()) {
				page++;
				click(client, index);
				wait = delay.asInt() * 4;
				return;
			}
		}
		page = 0;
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
		buys++;
		spent += paid;
		earned += flip ? paid * markup.get() / 100 : 0;
		SoundFx.play("hit.pling", 0.6F, 1.3F);
		Toasts.success(name(), new ItemStack(bought).getHoverName().getString() + " für " + amount(paid) + " gekauft");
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
