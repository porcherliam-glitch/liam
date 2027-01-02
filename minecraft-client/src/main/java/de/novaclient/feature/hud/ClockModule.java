package de.novaclient.feature.hud;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import de.novaclient.setting.BoolSetting;
import net.minecraft.client.Minecraft;

/** The real time, or the time of day inside the game. */
public final class ClockModule extends TextHudModule {
	private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter LONG = DateTimeFormatter.ofPattern("HH:mm:ss");

	private final BoolSetting seconds = bool("seconds", "Sekunden zeigen", false);
	private final BoolSetting gameTime = bool("game_time", "Auch die Zeit in der Welt zeigen", false);
	private final BoolSetting date = bool("date", "Datum zeigen", false);
	private final BoolSetting session = bool("session", "Zeigen, wie lange du schon spielst", false);
	private final long started = System.currentTimeMillis();

	public ClockModule() {
		super("clock", "Uhr", "Echte Uhrzeit, auf Wunsch mit Spielzeit, Datum und Spieldauer.", 0.008, 0.057, false);
	}

	@Override
	protected String text(Minecraft client) {
		String text = LocalTime.now().format(seconds.on() ? LONG : SHORT);
		if (date.on()) {
			text += "   " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM."));
		}
		if (session.on()) {
			long minutes = (System.currentTimeMillis() - started) / 60_000;
			text += "   seit " + (minutes >= 60 ? minutes / 60 + " h " : "") + minutes % 60 + " min";
		}
		if (gameTime.on() && client.level != null) {
			// A Minecraft day has 24000 ticks and starts at six in the morning.
			long ticks = (client.level.getDayTime() + 6000) % 24000;
			text += String.format("   Welt %02d:%02d", ticks / 1000, ticks % 1000 * 60 / 1000);
		}
		return text;
	}

	/** Sun or moon, whatever is up in the world. */
	@Override
	protected String icon(Minecraft client) {
		return gameTime.on() && client.level != null ? client.level.getDayTime() % 24000 < 12500 ? "sun" : "moon" : super.icon(client);
	}

	@Override
	protected int tint(Minecraft client) {
		return gameTime.on() && client.level != null && client.level.getDayTime() % 24000 < 12500 ? 0xFFFFC857 : super.tint(client);
	}
}
