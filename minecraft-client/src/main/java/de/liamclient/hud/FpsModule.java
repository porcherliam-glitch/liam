package de.liamclient.hud;

import de.liamclient.module.TextHudModule;
import net.minecraft.client.Minecraft;

public final class FpsModule extends TextHudModule {
	public FpsModule() {
		super("fps", "FPS-Anzeige", true, 0.01, 0.02);
	}

	@Override
	protected String text(Minecraft client) {
		return "FPS: " + client.getFps();
	}
}
