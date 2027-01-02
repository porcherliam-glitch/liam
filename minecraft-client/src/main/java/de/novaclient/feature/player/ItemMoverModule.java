package de.novaclient.feature.player;

import java.util.Arrays;
import java.util.Locale;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Moves one kind of item out of the inventory: into the selling window, into an order or onto the ground. */
public final class ItemMoverModule extends Module {
	public enum Kind {
		SELL("auto_sell", "Auto Sell", "Öffnet das Verkaufsfenster, legt Items hinein und schließt es (Auto Sell Chest)."),
		ORDER("order_dropper", "Order Dropper", "Legt passende Items in jede Bestellung, Kiste oder jeden Shop, den du öffnest."),
		DROP("bone_dropper", "Bone Dropper", "Wirft Knochen und Pfeile aus Inventar und offenen Kisten auf den Boden.");

		private final String id;
		private final String title;
		private final String description;

		Kind(String id, String title, String description) {
			this.id = id;
			this.title = title;
			this.description = description;
		}
	}

	private final Kind kind;
	private final TextSetting items;
	private final TextSetting command;
	private final NumberSetting least;
	private final NumberSetting delay = number("delay", "Pause (Ticks)", 1, 0, 10, 1);
	private final NumberSetting keep = number("keep", "So viele immer behalten", 0, 0, 2000, 16);
	private final BoolSetting report = bool("report", "Melden, wie viel es war", true);
	private final BoolSetting whole;
	private final NumberSetting pause;
	private int amount;
	private int quietFor;
	private int wait;
	private int opening;
	private boolean moved;

	public ItemMoverModule(Kind kind) {
		super(kind.id, kind.title, Category.BOTS, kind.description);
		this.kind = kind;
		items = text("items", "Welche Items", kind == Kind.DROP ? "bone, arrow" : "", kind == Kind.DROP ? "bone, arrow" : "leer = das in deiner Hand");
		command = kind == Kind.SELL ? text("command", "Befehl", "/sell", "/sell") : null;
		whole = kind == Kind.ORDER ? bool("whole", "Nur volle Stapel", false) : null;
		pause = kind == Kind.SELL ? number("pause", "Pause zwischen zwei Verkäufen (Sek.)", 1, 1, 120, 1) : null;
		least = kind == Kind.SELL ? number("least", "Ab so vielen Items", 64, 1, 2000, 1) : null;
	}

	private boolean fits(Minecraft client, ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		if (items.get().isBlank()) {
			return stack.is(client.player.getMainHandItem().getItem());
		}
		String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
		return Arrays.stream(items.get().split(",")).anyMatch(part -> name.equals(part.trim().toLowerCase(Locale.ROOT)));
	}

	private int count(Minecraft client) {
		int count = 0;
		for (int slot = 0; slot < 36; slot++) {
			ItemStack stack = client.player.getInventory().getItem(slot);
			count += fits(client, stack) ? stack.getCount() : 0;
		}
		return count;
	}

	@Override
	protected void onDisable(Minecraft client) {
		tell();
	}

	private void tell() {
		if (amount > 0 && report.on()) {
			Toasts.success(name(), amount + (kind == Kind.SELL ? " Stück verkauft" : kind == Kind.ORDER ? " Stück geliefert" : " Stück weggeworfen"));
		}
		amount = 0;
	}

	@Override
	public void onTick(Minecraft client) {
		if (++quietFor == 40) {
			tell();
		}
		if (--wait > 0) {
			return;
		}
		AbstractContainerMenu menu = client.player.containerMenu;
		boolean own = menu == client.player.inventoryMenu;
		if (kind == Kind.SELL && own) {
			moved = false;
			if (count(client) >= least.asInt() + keep.asInt() && client.screen == null && --opening <= 0) {
				String text = command.get().trim();
				client.player.connection.sendCommand(text.startsWith("/") ? text.substring(1) : text);
				// Wait for the window before asking again.
				opening = 60;
			}
			return;
		}
		if (own && kind != Kind.DROP || own && client.screen != null) {
			return;
		}
		for (Slot slot : menu.slots) {
			boolean mine = slot.container == client.player.getInventory();
			if (!fits(client, slot.getItem()) || !mine && kind != Kind.DROP || own && slot.index < 9
					|| whole != null && whole.on() && slot.getItem().getCount() < slot.getItem().getMaxStackSize() || mine && keep.get() > 0 && count(client) - slot.getItem().getCount() < keep.asInt()) {
				continue;
			}
			ItemStack before = slot.getItem().copy();
			Hotbar.click(client, slot.index, kind == Kind.DROP ? 1 : 0, kind == Kind.DROP ? ClickType.THROW : ClickType.QUICK_MOVE);
			wait = delay.asInt() + 1;
			if (!ItemStack.matches(before, slot.getItem())) {
				moved = true;
				amount += before.getCount() - slot.getItem().getCount();
				quietFor = 0;
				return;
			}
		}
		if (kind == Kind.SELL && moved) {
			client.player.closeContainer();
			opening = pause.asInt() * 20;
		}
	}
}
