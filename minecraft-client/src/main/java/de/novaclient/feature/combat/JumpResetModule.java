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
import net.minecraft.world.damagesource.DamageSource;

public final class JumpResetModule extends Module {
	private final NumberSetting chance = number("chance", "Wie oft (%)", 100, 10, 100, 5);
	private final RangeSetting delay = range("delay", "Zufällige Verzögerung (Ticks)", 0, 0, 0, 5, 1);
	private final BoolSetting facing = bool("facing", "Nur wenn du den Gegner ansiehst", false);
	private final BoolSetting moving = bool("moving", "Nur beim Vorwärtslaufen", false);
	private final BoolSetting hits = bool("hits", "Nur bei Treffern von Gegnern (nicht bei Feuer oder Fall)", true);
	private int hurtBefore;
	private int wait = -1;

	public JumpResetModule() {
		super("jump_reset", "Jump Reset", Category.COMBAT, "Springt genau beim Treffer, das verringert den Rückstoß.");
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		DamageSource source = player.getLastDamageSource();
		if (player.hurtTime > hurtBefore && (!hits.on() || source != null && source.getEntity() != null) && ThreadLocalRandom.current().nextInt(100) < chance.asInt() && (!moving.on() || client.options.keyUp.isDown())
				&& (!facing.on() || Combat.target() != null && Aim.angleTo(player, Combat.target().getEyePosition()) < 60)) {
			wait = delay.randomInt();
		}
		hurtBefore = player.hurtTime;
		if (wait >= 0 && wait-- == 0 && player.onGround() && client.screen == null) {
			player.jumpFromGround();
		}
	}
}
