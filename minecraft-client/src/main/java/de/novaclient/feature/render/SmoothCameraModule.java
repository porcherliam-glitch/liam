package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import net.minecraft.client.Minecraft;

public final class SmoothCameraModule extends Module {
	public SmoothCameraModule() {
		super("smooth_camera", "SmoothCamera", Category.RENDER, "Weiche Kamera wie im Film.");
	}

	@Override
	public void onTick(Minecraft client) {
		client.options.smoothCamera = true;
	}

	@Override
	protected void onDisable(Minecraft client) {
		if (client.options != null) {
			client.options.smoothCamera = false;
		}
	}
}
