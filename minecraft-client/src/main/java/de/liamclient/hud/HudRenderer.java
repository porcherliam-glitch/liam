package de.liamclient.hud;

import de.liamclient.gui.ClickGuiScreen;
import de.liamclient.gui.HudEditScreen;
import de.liamclient.module.HudModule;
import de.liamclient.module.ModuleManager;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Draws all enabled HUD modules while playing. */
public final class HudRenderer implements HudElement {
	private final ModuleManager modules;

	public HudRenderer(ModuleManager modules) {
		this.modules = modules;
	}

	@Override
	public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
		Minecraft client = Minecraft.getInstance();
		// F1 and F3 hide the HUD. It would shine through our menu, and the editor draws the boxes itself.
		if (client.player == null || client.options.hideGui || client.getDebugOverlay().showDebugScreen()
				|| client.screen instanceof ClickGuiScreen || client.screen instanceof HudEditScreen) {
			return;
		}
		for (HudModule module : modules.hudModules()) {
			if (!module.isEnabled()) {
				continue;
			}
			int width = module.width(client, false);
			int height = module.height(client, false);
			if (width <= 0 || height <= 0) {
				continue;
			}
			module.draw(graphics, client, module.x(graphics.guiWidth(), width), module.y(graphics.guiHeight(), height), false);
		}
	}
}
