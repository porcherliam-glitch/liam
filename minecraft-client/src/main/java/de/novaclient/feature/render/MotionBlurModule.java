package de.novaclient.feature.render;

import de.novaclient.fx.ScreenLook;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;

public final class MotionBlurModule extends Module {
	private final NumberSetting strength = number("strength", "Stärke (%)", 50, 10, 90, 5);

	public MotionBlurModule() {
		super("motion_blur", "Motion Blur", Category.RENDER, "Weiche Bewegungen wie in einem Film.");
	}

	public void draw() {
		ScreenLook.motionBlur(strength.asFloat() / 100);
	}

	@Override
	protected void onDisable(Minecraft client) {
		ScreenLook.endMotionBlur();
	}
}
