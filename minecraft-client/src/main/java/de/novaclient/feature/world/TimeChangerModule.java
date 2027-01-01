package de.novaclient.feature.world;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;

public final class TimeChangerModule extends Module {
	private final ModeSetting time = mode("time", "Tageszeit", "Tag", "Sonnenuntergang", "Nacht", "Mitternacht", "Sonnenaufgang", "Eigene Uhrzeit", "Schneller Tag");
	private final NumberSetting hour = number("hour", "Uhrzeit", 18, 0, 23.75, 0.25);
	private final NumberSetting speed = number("speed", "Ein Tag dauert (Sek.)", 60, 10, 600, 10);

	public TimeChangerModule() {
		super("time_changer", "TimeChanger", Category.WORLD, "Eigene Tageszeit (nur für dich).");
		hour.showIf(() -> time.index() == 5);
		speed.showIf(() -> time.index() == 6);
	}

	@Override
	public void onTick(Minecraft client) {
		long ticks = switch (time.get()) {
			case "Sonnenuntergang" -> 12500;
			case "Nacht" -> 14500;
			case "Mitternacht" -> 18000;
			case "Sonnenaufgang" -> 23200;
			// A day begins at six in the morning.
			case "Eigene Uhrzeit" -> Math.round((hour.get() + 18) % 24 * 1000);
			case "Schneller Tag" -> (long) (System.currentTimeMillis() % (speed.asInt() * 1000L) * 24.0 / speed.asInt());
			default -> 6000;
		};
		client.level.setTimeFromServer(client.level.getGameTime(), ticks, false);
	}
}
