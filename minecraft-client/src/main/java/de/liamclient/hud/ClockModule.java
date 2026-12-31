package de.liamclient.hud;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import de.liamclient.module.TextHudModule;
import net.minecraft.client.Minecraft;

public final class ClockModule extends TextHudModule {
	private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("HH:mm");

	public ClockModule() {
		super("clock", "Uhrzeit", false, 0.01, 0.30);
	}

	@Override
	protected String text(Minecraft client) {
		return "Uhr: " + LocalTime.now().format(FORMAT);
	}
}
