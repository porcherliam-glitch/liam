package de.novaclient.feature.combat;

import java.util.concurrent.ThreadLocalRandom;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.RangeSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;

/** Stops sprinting for a moment after a hit, so that the next one pushes the opponent further. */
public final class WTapModule extends Module {
	private final ModeSetting type = mode("type", "Art", "W loslassen", "Kurz rückwärts", "Nur Sprint neu starten");
	private final RangeSetting hold = range("hold", "Dauer (Ticks)", 1, 2, 1, 8, 1);
	private final NumberSetting chance = number("chance", "Wie oft (%)", 100, 10, 100, 5);
	private int ticks;

	public WTapModule() {
		super("w_tap", "W Tap", Category.COMBAT, "Mehr Rückstoß: setzt nach einem Treffer den Sprint kurz neu an.");
	}

	public void onAttack(Minecraft client) {
		if (isEnabled() && client.player.isSprinting() && ThreadLocalRandom.current().nextInt(100) < chance.asInt()) {
			ticks = hold.randomInt();
			if (type.index() == 2) {
				client.player.connection.send(new ServerboundPlayerCommandPacket(client.player, ServerboundPlayerCommandPacket.Action.STOP_SPRINTING));
				client.player.connection.send(new ServerboundPlayerCommandPacket(client.player, ServerboundPlayerCommandPacket.Action.START_SPRINTING));
				ticks = 0;
			}
		}
	}

	/** Read by the input mixin. */
	public boolean releasesForward() {
		return isEnabled() && ticks > 0;
	}

	/** Read by the input mixin. */
	public boolean goesBack() {
		return releasesForward() && type.index() == 1;
	}

	@Override
	public void alwaysTick(Minecraft client) {
		if (ticks > 0) {
			ticks--;
		}
	}
}
