package de.novaclient.feature.hud;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import de.novaclient.setting.BoolSetting;
import de.novaclient.ui.render.Icon;
import net.minecraft.client.Minecraft;

/** The real time, or the time of day inside the game. */
public final class ClockModule extends TextHudModule {
	private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter LONG = DateTimeFormatter.ofPattern("HH:mm:ss");

	private final BoolSetting seconds = bool("seconds", "Sekunden zeigen", false);
	private final BoolSetting gameTime = bool("game_time", "Auch Spielzeit zeigen", false);

	public ClockModule() {
		super("clock", "Uhr", "Echte Uhrzeit, auf Wunsch mit Spielzeit.", Icon.CLOCK, 0.008, 0.057, false);
	}

	@Override
	protected String text(Minecraft client) {
		String text = LocalTime.now().format(seconds.on() ? LONG : SHORT);
		if (gameTime.on() && client.level != null) {
			// A Minecraft day has 24000 ticks and starts at six in the morning.
			long ticks = (client.level.getDayTime() + 6000) % 24000;
			text += String.format("   Spiel %02d:%02d", ticks / 1000, ticks % 1000 * 60 / 1000);
		}
		return text;
	}
}
