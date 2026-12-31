package de.novaclient.feature.hud;

import java.util.Locale;

import de.novaclient.ui.render.Icon;
import net.minecraft.client.Minecraft;

/** Horizontal speed in blocks per second. */
public final class SpeedModule extends TextHudModule {
	private double blocksPerSecond;

	public SpeedModule() {
		super("speed_display", "Tempo", "Dein Tempo in Blöcken pro Sekunde.", Icon.MOVEMENT, 0.992, 0.985, false);
	}

	@Override
	public void onTick(Minecraft client) {
		double dx = client.player.getX() - client.player.xo;
		double dz = client.player.getZ() - client.player.zo;
		blocksPerSecond = Math.sqrt(dx * dx + dz * dz) * 20;
	}

	@Override
	protected String text(Minecraft client) {
		return String.format(Locale.ROOT, "%.1f Blöcke/s", blocksPerSecond);
	}
}
