package de.novaclient.ui;

import com.mojang.blaze3d.platform.Window;
import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.module.HudModule;
import de.novaclient.ui.component.NovaScreen;
import de.novaclient.ui.component.Toasts;
import de.novaclient.ui.hudeditor.HudEditorScreen;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.UiScale;
import de.novaclient.util.CostMeter;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Draws all enabled displays, messages and the closing animation of the menu during the game. */
public final class HudRenderer implements HudElement {
	private final Canvas canvas = new Canvas();

	@Override
	public void render(GuiGraphics graphics, DeltaTracker delta) {
		Minecraft client = Minecraft.getInstance();
		Window window = client.getWindow();
		// The editor draws the displays itself; F3 needs the space.
		if (client.player != null && !(client.screen instanceof HudEditorScreen) && !client.getDebugOverlay().showDebugScreen()) {
			canvas.begin(graphics, 1);
			for (HudModule module : Modules.hud()) {
				if (module.isEnabled()) {
					drawModule(module, client, window.getWidth(), window.getHeight());
				}
			}
			if (!(client.screen instanceof NovaScreen)) {
				float scale = UiScale.menu();
				canvas.save();
				canvas.scale(scale, 0, 0);
				Toasts.render(canvas, window.getWidth() / scale, window.getHeight() / scale);
				canvas.restore();
			}
			canvas.end();
		}
		NovaScreen.renderLeaving(graphics);
	}

	private void drawModule(HudModule module, Minecraft client, float screenWidth, float screenHeight) {
		long start = System.nanoTime();
		try {
			float width = module.width(client, false);
			if (width <= 0) {
				return;
			}
			float height = module.height(client, false);
			float scale = module.pixelsPerUnit();
			canvas.save();
			canvas.translate(Math.round(module.x(screenWidth, width * scale)), Math.round(module.y(screenHeight, height * scale)));
			canvas.scale(scale, 0, 0);
			module.draw(canvas, client, width, height, false);
			canvas.restore();
			CostMeter.draw(module, System.nanoTime() - start);
		} catch (RuntimeException exception) {
			// One broken display must not crash the game.
			NovaClient.LOGGER.error("Display {} failed, switching it off", module.id(), exception);
			module.setEnabled(false);
			canvas.begin(canvas.target(), 1);
		}
	}
}
