package de.novaclient.feature.world;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import net.minecraft.client.Minecraft;

public final class TimeChangerModule extends Module {
	private final ModeSetting time = mode("time", "Tageszeit", "Tag", "Sonnenuntergang", "Nacht", "Mitternacht", "Sonnenaufgang");

	public TimeChangerModule() {
		super("time_changer", "TimeChanger", Category.WORLD, "Eigene Tageszeit (nur für dich).");
	}

	@Override
	public void onTick(Minecraft client) {
		long ticks = switch (time.get()) {
			case "Sonnenuntergang" -> 12500;
			case "Nacht" -> 14500;
			case "Mitternacht" -> 18000;
			case "Sonnenaufgang" -> 23200;
			default -> 6000;
		};
		client.level.setTimeFromServer(client.level.getGameTime(), ticks, false);
	}
}
