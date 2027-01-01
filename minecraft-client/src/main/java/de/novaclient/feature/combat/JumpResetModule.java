package de.novaclient.feature.combat;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class JumpResetModule extends Module {
	private final NumberSetting chance = number("chance", "Wie oft (%)", 100, 10, 100, 5);
	private int hurtBefore;

	public JumpResetModule() {
		super("jump_reset", "Jump Reset", Category.COMBAT, "Springt genau beim Treffer, das verringert den Rückstoß.");
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (player.hurtTime > hurtBefore && player.onGround() && client.screen == null && ThreadLocalRandom.current().nextInt(100) < chance.asInt()) {
			player.jumpFromGround();
		}
		hurtBefore = player.hurtTime;
	}
}
