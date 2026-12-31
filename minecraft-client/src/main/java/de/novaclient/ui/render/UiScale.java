package de.novaclient.ui.render;

import com.mojang.blaze3d.platform.Window;
import de.novaclient.config.ClientSettings;
import net.minecraft.client.Minecraft;

/** Size of the interface: grows with the window, never gets smaller than readable. */
public final class UiScale {
	private UiScale() {
	}

	private static float base(float smallest) {
		Window window = Minecraft.getInstance().getWindow();
		return Math.max(smallest, Math.min(window.getWidth() / 1280F, window.getHeight() / 720F));
	}

	/** Real pixels per unit in the menus. */
	public static float menu() {
		return base(1) * ClientSettings.INSTANCE.menuScale();
	}

	/** Real pixels per unit of the on-screen displays. */
	public static float hud() {
		return base(0.85F) * ClientSettings.INSTANCE.hudScale();
	}
}
