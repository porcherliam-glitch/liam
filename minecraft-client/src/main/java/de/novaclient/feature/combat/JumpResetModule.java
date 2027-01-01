package de.novaclient.feature.combat;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.fx.Combat;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.RangeSetting;
import de.novaclient.util.Aim;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class JumpResetModule extends Module {
	private final NumberSetting chance = number("chance", "Wie oft (%)", 100, 10, 100, 5);
	private final RangeSetting delay = range("delay", "Zufällige Verzögerung (Ticks)", 0, 0, 0, 5, 1);
	private final BoolSetting facing = bool("facing", "Nur wenn du den Gegner ansiehst", false);
	private final BoolSetting moving = bool("moving", "Nur beim Vorwärtslaufen", false);
	private int hurtBefore;
	private int wait = -1;

	public JumpResetModule() {
		super("jump_reset", "Jump Reset", Category.COMBAT, "Springt genau beim Treffer, das verringert den Rückstoß.");
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (player.hurtTime > hurtBefore && ThreadLocalRandom.current().nextInt(100) < chance.asInt() && (!moving.on() || client.options.keyUp.isDown())
				&& (!facing.on() || Combat.target() != null && Aim.angleTo(player, Combat.target().getEyePosition()) < 60)) {
			wait = delay.randomInt();
		}
		hurtBefore = player.hurtTime;
		if (wait >= 0 && wait-- == 0 && player.onGround() && client.screen == null) {
			player.jumpFromGround();
		}
	}
}
