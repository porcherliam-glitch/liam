package de.novaclient.feature.hud;

import de.novaclient.Modules;
import de.novaclient.ui.render.Icon;
import net.minecraft.client.Minecraft;

public final class FpsModule extends TextHudModule {
	public FpsModule() {
		super("fps", "FPS", "Bilder pro Sekunde.", Icon.GAUGE, 0.008, 0.01, false);
	}

	@Override
	protected String text(Minecraft client) {
		return Modules.FAKE_FPS.change(client.getFps()) + " FPS";
	}
}
