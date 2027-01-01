package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;

/** Always keeps TNT minecarts at the same place of the hotbar. */
public final class CartRefillModule extends Module {
	private final NumberSetting slot = number("slot", "Platz in der Hotbar", 8, 1, 9, 1);
	private int wait;

	public CartRefillModule() {
		super("cart_refill", "Cart Refill", Category.COMBAT, "Hält immer eine TNT-Lore in der Hotbar bereit.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (--wait > 0 || !Hotbar.canSort(client) || Hotbar.find(client, stack -> stack.is(Items.TNT_MINECART)) >= 0) {
			return;
		}
		int from = Hotbar.findAnywhere(client, stack -> stack.is(Items.TNT_MINECART));
		if (from >= 0) {
			Hotbar.swap(client, from, slot.asInt() - 1);
			wait = 4;
		}
	}
}
