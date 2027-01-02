package de.novaclient.feature.movement;

import de.novaclient.fx.Marks;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;

public final class PerfectWindModule extends Module {
	private final NumberSetting pitch = number("pitch", "Ab Blick nach unten (Grad)", 60, 30, 89, 1);
	private final BoolSetting sprint = bool("sprint", "Nur beim Sprinten", false);
	private final BoolSetting offhand = bool("offhand", "Auch mit Windkugel in der zweiten Hand", true);
	private final BoolSetting boost = bool("boost", "Vorher lossprinten (weiter)", true);
	private final BoolSetting effect = bool("effect", "Lichtwelle beim Absprung", true);
	private boolean wasDown;

	public PerfectWindModule() {
		super("perfect_wind", "Perfect Wind Charge", Category.MOVEMENT, "Springt genau im richtigen Moment, wenn du eine Windkugel nach unten wirfst.");
	}

	@Override
	public void onTick(Minecraft client) {
		boolean down = client.screen == null && client.options.keyUse.isDown();
		if (down && !wasDown && (client.player.getMainHandItem().is(Items.WIND_CHARGE) || offhand.on() && client.player.getOffhandItem().is(Items.WIND_CHARGE))
				&& client.player.getXRot() > pitch.get() && (!sprint.on() || client.player.isSprinting()) && client.player.onGround()) {
			if (boost.on() && client.player.input.hasForwardImpulse() && client.player.getFoodData().getFoodLevel() > 6) {
				client.player.setSprinting(true);
			}
			client.player.jumpFromGround();
			if (effect.on()) {
				Marks.arrival(client.player.position(), 0xFFBFE6FF, 1.1F);
			}
		}
		wasDown = down;
	}
}
