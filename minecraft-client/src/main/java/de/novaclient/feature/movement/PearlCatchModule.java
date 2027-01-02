package de.novaclient.feature.movement;

import de.novaclient.fx.Marks;
import de.novaclient.module.Category;
import de.novaclient.module.OneShotModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;

/** Ender pearl and wind charge right behind each other: you arrive much sooner. */
public final class PearlCatchModule extends OneShotModule {
	private final NumberSetting delay = number("delay", "Pause vor der Windkugel (Ticks)", 1, 1, 8, 1);

	private final NumberSetting angle = number("angle", "Wurf nach oben (Grad)", 86, 45, 90, 1);
	private final BoolSetting jump = bool("jump", "Vorher springen", false);
	private final BoolSetting effect = bool("effect", "Lichtwelle beim Wurf", true);
	private final BoolSetting look = bool("look", "Genau dorthin werfen, wo du hinschaust", false);

	public PearlCatchModule() {
		super("pearl_catch", "Auto Pearl Catch", Category.MOVEMENT, "Eigene Taste: Perle nach oben werfen und mit der Windkugel treffen.");
	}

	@Override
	protected boolean step(Minecraft client, int step) {
		int pearl = Hotbar.find(client, stack -> stack.is(Items.ENDER_PEARL));
		int charge = Hotbar.find(client, stack -> stack.is(Items.WIND_CHARGE));
		if (charge < 0 || step == 0 && pearl < 0) {
			return fail("Du brauchst Enderperle und Windkugel in der Hotbar");
		}
		if (jump.on() && step == 0 && client.player.onGround()) {
			client.player.jumpFromGround();
		}
		if (effect.on() && step > 0) {
			Marks.arrival(client.player.position(), 0xFF2BE0B0, 1);
		}
		Hotbar.useLooking(client, step == 0 ? pearl : charge, client.player.getYRot(), look.on() ? client.player.getXRot() : -angle.asFloat());
		pause(delay.asInt());
		return step == 0;
	}
}
