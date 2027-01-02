package de.novaclient.feature.world;

import java.time.LocalTime;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;

public final class TimeChangerModule extends Module {
	private final ModeSetting time = mode("time", "Tageszeit", "Tag", "Sonnenuntergang", "Nacht", "Mitternacht", "Sonnenaufgang", "Eigene Uhrzeit", "Schneller Tag", "Echte Uhrzeit von deinem PC");
	private final NumberSetting hour = number("hour", "Uhrzeit", 18, 0, 23.75, 0.25);
	private final NumberSetting speed = number("speed", "Ein Tag dauert (Sek.)", 60, 10, 600, 10);
	private final ModeSetting moon = mode("moon", "Mond", "Wie auf dem Server", "Vollmond", "Halbmond", "Neumond");
	private final BoolSetting soft = bool("soft", "Weicher Übergang", true);
	private double shown = -1;

	public TimeChangerModule() {
		super("time_changer", "TimeChanger", Category.WORLD, "Eigene Tageszeit (nur für dich), auch die echte Uhrzeit, mit weichem Übergang und wählbarem Mond.");
		hour.showIf(() -> time.index() == 5);
		speed.showIf(() -> time.index() == 6);
	}

	@Override
	protected void onEnable(Minecraft client) {
		shown = -1;
	}

	/** A day begins at six in the morning. */
	private static long ticks(double hour) {
		return Math.round((hour + 18) % 24 * 1000);
	}

	@Override
	public void onTick(Minecraft client) {
		LocalTime now = LocalTime.now();
		long wanted = switch (time.index()) {
			case 1 -> 12500;
			case 2 -> 14500;
			case 3 -> 18000;
			case 4 -> 23200;
			case 5 -> ticks(hour.get());
			case 6 -> (long) (System.currentTimeMillis() % (speed.asInt() * 1000L) * 24.0 / speed.asInt());
			case 7 -> ticks(now.getHour() + now.getMinute() / 60.0 + now.getSecond() / 3600.0);
			default -> 6000;
		};
		if (shown < 0) {
			shown = client.level.getDayTime() % 24000;
		}
		// The shorter way around the clock
		double away = ((wanted - shown) % 24000 + 36000) % 24000 - 12000;
		shown = !soft.on() || Math.abs(away) < 30 || time.index() == 6 ? wanted : (shown + away * 0.10 + 24000) % 24000;
		long day = switch (moon.index()) {
			case 1 -> 0;
			case 2 -> 2;
			case 3 -> 4;
			default -> client.level.getDayTime() / 24000 % 8;
		};
		client.level.setTimeFromServer(client.level.getGameTime(), day * 24000 + Math.round(shown), false);
	}
}
