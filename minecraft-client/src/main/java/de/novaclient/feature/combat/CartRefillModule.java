package de.novaclient.feature.combat;

import java.util.function.Predicate;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Always keeps TNT minecarts at the same place of the hotbar. */
public final class CartRefillModule extends Module {
	private final NumberSetting slot = number("slot", "Platz in der Hotbar", 8, 1, 9, 1);
	private final BoolSetting rails = bool("rails", "Auch Schienen nachfüllen", true);
	private final NumberSetting railSlot = number("rail_slot", "Platz der Schienen", 7, 1, 9, 1);
	private final NumberSetting pause = number("pause", "Pause (Ticks)", 4, 1, 20, 1);
	private final BoolSetting warn = bool("warn", "Warnen, wenn keine Loren mehr da sind", true);
	private boolean warned;
	private int wait;

	public CartRefillModule() {
		super("cart_refill", "Cart Refill", Category.COMBAT, "Hält immer eine TNT-Lore in der Hotbar bereit.");
	}

	@Override
	public void onTick(Minecraft client) {
		boolean any = Hotbar.findAnywhere(client, stack -> stack.is(Items.TNT_MINECART)) >= 0;
		if (warn.on() && warned && !any) {
			Toasts.error(name(), "Keine TNT-Loren mehr");
		}
		warned = any;
		if (--wait > 0 || !Hotbar.canSort(client)) {
			return;
		}
		if (!fill(client, stack -> stack.is(Items.TNT_MINECART), slot.asInt() - 1) && rails.on()) {
			fill(client, stack -> stack.is(ItemTags.RAILS), railSlot.asInt() - 1);
		}
	}

	private boolean fill(Minecraft client, Predicate<ItemStack> wanted, int place) {
		int from = Hotbar.find(client, wanted) >= 0 ? -1 : Hotbar.findAnywhere(client, wanted);
		if (from < 0) {
			return false;
		}
		Hotbar.swap(client, from, place);
		wait = pause.asInt();
		return true;
	}
}
