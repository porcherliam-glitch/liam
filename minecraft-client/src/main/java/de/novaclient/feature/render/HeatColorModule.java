package de.novaclient.feature.render;

import de.novaclient.mixin.OverlayTextureAccessor;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;

/** The color in which creatures flash when they are hit. */
public final class HeatColorModule extends Module {
	private static final int NORMAL = 0xB2FF0000;

	private final NumberSetting strength = number("strength", "Stärke (%)", 70, 10, 100, 5);
	private final ThemedColor color = themedColor();
	private int shown = NORMAL;

	public HeatColorModule() {
		super("heat_color", "Heat Color", Category.RENDER, "Getroffene Gegner leuchten in deiner Farbe statt rot.");
	}

	@Override
	public void onTick(Minecraft client) {
		// Less opacity means more color here: the texture says how much of the skin stays.
		show(client, (255 - Math.round(strength.asFloat() * 2.0F)) << 24 | color.argb() & 0xFFFFFF);
	}

	@Override
	protected void onDisable(Minecraft client) {
		show(client, NORMAL);
	}

	private void show(Minecraft client, int now) {
		if (now == shown || client.gameRenderer == null) {
			return;
		}
		shown = now;
		var texture = ((OverlayTextureAccessor) client.gameRenderer.overlayTexture()).nova$texture();
		for (int x = 0; x < 16; x++) {
			for (int y = 0; y < 8; y++) {
				texture.getPixels().setPixel(x, y, now);
			}
		}
		texture.upload();
	}
}
