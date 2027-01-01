package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;

/** Jumps with a wind charge under the feet. */
public final class WindHopModule extends Module {
	private int ticks;

	public WindHopModule() {
		super("wind_hop", "Wind Charge Hop", Category.MOVEMENT, "Eigene Taste: springt mit einer Windkugel hoch in die Luft.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		ticks = 0;
	}

	@Override
	public void onTick(Minecraft client) {
		int slot = Hotbar.find(client, stack -> stack.is(Items.WIND_CHARGE));
		if (slot < 0) {
			Toasts.error("Wind Charge Hop", "Keine Windkugel in der Hotbar");
			setEnabled(false);
			return;
		}
		if (ticks == 0 && client.player.onGround()) {
			client.player.jumpFromGround();
		}
		if (++ticks == 2) {
			Hotbar.useLooking(client, slot, client.player.getYRot(), 90);
			setEnabled(false);
		}
	}
}
