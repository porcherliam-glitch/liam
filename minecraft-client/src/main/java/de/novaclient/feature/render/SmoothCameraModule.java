package de.novaclient.feature.render;

import de.novaclient.Modules;
import de.novaclient.fx.Combat;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import net.minecraft.client.Minecraft;

/** Soft movements of the view, as strong as you like. The mouse mixin passes every movement through here. */
public final class SmoothCameraModule extends Module {
	private final ModeSetting when = mode("when", "Wann", "Immer", "Nur beim Zoomen", "Nur in der Außenansicht", "Nur ohne Gegner");
	private final NumberSetting strength = number("strength", "Wie weich (%)", 55, 5, 100, 5);
	private double restX;
	private double restY;

	public SmoothCameraModule() {
		super("smooth_camera", "Smooth Camera", Category.RENDER, "Weiche Kamera wie im Film, stufenlos einstellbar.");
	}

	private boolean works(Minecraft client) {
		return isEnabled() && switch (when.index()) {
			case 1 -> Modules.ZOOM.isZooming();
			case 2 -> !client.options.getCameraType().isFirstPerson();
			case 3 -> Combat.target() == null;
			default -> true;
		};
	}

	/** Takes a movement of the mouse and returns the part that is to be made now. */
	public double[] soften(Minecraft client, double x, double y) {
		if (!works(client)) {
			double[] all = {x + restX, y + restY};
			restX = 0;
			restY = 0;
			return all;
		}
		restX += x;
		restY += y;
		// What is left shrinks by the same share per second, no matter how many pictures are drawn.
		double share = 1 - Math.exp(-AnimationManager.delta() * (28 - 25 * strength.get() / 100));
		double[] now = {restX * share, restY * share};
		restX -= now[0];
		restY -= now[1];
		return now;
	}
}
