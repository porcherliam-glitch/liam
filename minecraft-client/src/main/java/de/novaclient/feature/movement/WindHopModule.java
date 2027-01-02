package de.novaclient.feature.movement;

import de.novaclient.fx.Marks;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.component.Toasts;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;

/** Jumps with a wind charge under the feet. */
public final class WindHopModule extends Module {
	private final ModeSetting way = mode("way", "Richtung", "Hoch", "Weit nach vorne", "Nach hinten weg");
	private final BoolSetting jump = bool("jump", "Vorher springen", true);
	private final NumberSetting count = number("count", "Wie viele Kugeln nacheinander", 1, 1, 4, 1);
	private final BoolSetting effect = bool("effect", "Lichtwelle beim Absprung", true);
	private int thrown;
	private final NumberSetting wait = number("wait", "Kugel nach (Ticks)", 2, 1, 6, 1);
	private int ticks;

	public WindHopModule() {
		super("wind_hop", "Wind Charge Hop", Category.MOVEMENT, "Eigene Taste: springt mit einer oder mehreren Windkugeln hoch in die Luft.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		ticks = 0;
		thrown = 0;
	}

	@Override
	public void onTick(Minecraft client) {
		int slot = Hotbar.find(client, stack -> stack.is(Items.WIND_CHARGE));
		if (slot < 0) {
			Toasts.error("Wind Charge Hop", "Keine Windkugel in der Hotbar");
			setEnabled(false);
			return;
		}
		if (jump.on() && ticks == 0 && client.player.onGround()) {
			client.player.jumpFromGround();
		}
		if (++ticks >= wait.asInt()) {
			Hotbar.useLooking(client, slot, client.player.getYRot() + (way.index() == 1 ? 180 : 0), way.index() == 0 ? 90 : 62);
			if (effect.on()) {
				Marks.arrival(client.player.position(), 0xFFBFE6FF, 1.2F);
			}
			if (++thrown >= count.asInt()) {
				setEnabled(false);
			} else {
				// The next one as soon as you fall again
				ticks = -4;
			}
		}
	}
}
