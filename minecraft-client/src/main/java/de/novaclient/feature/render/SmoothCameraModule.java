package de.novaclient.feature.render;

import de.novaclient.Modules;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import net.minecraft.client.Minecraft;

public final class SmoothCameraModule extends Module {
	private final ModeSetting when = mode("when", "Wann", "Immer", "Nur beim Zoomen", "Nur in der Außenansicht");

	public SmoothCameraModule() {
		super("smooth_camera", "SmoothCamera", Category.RENDER, "Weiche Kamera wie im Film.");
	}

	@Override
	public void onTick(Minecraft client) {
		client.options.smoothCamera = switch (when.index()) {
			case 1 -> Modules.ZOOM.isZooming();
			case 2 -> !client.options.getCameraType().isFirstPerson();
			default -> true;
		};
	}

	@Override
	protected void onDisable(Minecraft client) {
		if (client.options != null) {
			client.options.smoothCamera = false;
		}
	}
}
