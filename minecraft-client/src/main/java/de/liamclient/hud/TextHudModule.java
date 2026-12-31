package de.liamclient.hud;

import de.liamclient.gui.Draw;
import de.liamclient.gui.Theme;
import de.liamclient.module.HudModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** A HUD pill with a single line of text. */
abstract class TextHudModule extends HudModule {
	TextHudModule(String id, String name, String description, double defaultX, double defaultY) {
		super(id, name, description, defaultX, defaultY);
	}

	protected abstract String text(Minecraft client);

	@Override
	public int width(Minecraft client, boolean preview) {
		return client.font.width(text(client)) + 14;
	}

	@Override
	public int height(Minecraft client, boolean preview) {
		return 15;
	}

	@Override
	public void draw(GuiGraphics graphics, Minecraft client, int x, int y, boolean preview) {
		Draw.pill(graphics, x, y, width(client, preview), 15);
		graphics.drawString(client.font, text(client), x + 7, y + 4, Theme.TEXT);
	}
}
