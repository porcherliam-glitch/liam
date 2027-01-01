package de.novaclient.feature.movement;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;

public final class PerfectWindModule extends Module {
	private boolean wasDown;

	public PerfectWindModule() {
		super("perfect_wind", "Perfect Wind Charge", Category.MOVEMENT, "Springt genau im richtigen Moment, wenn du eine Windkugel nach unten wirfst.");
	}

	@Override
	public void onTick(Minecraft client) {
		boolean down = client.screen == null && client.options.keyUse.isDown();
		if (down && !wasDown && client.player.getMainHandItem().is(Items.WIND_CHARGE) && client.player.getXRot() > 60 && client.player.onGround()) {
			client.player.jumpFromGround();
		}
		wasDown = down;
	}
}
