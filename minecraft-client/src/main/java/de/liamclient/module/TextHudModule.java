package de.liamclient.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** A HUD box with a single line of text. */
public abstract class TextHudModule extends HudModule {
	private static final int PADDING = 3;

	protected TextHudModule(String id, String name, boolean enabledByDefault, double defaultX, double defaultY) {
		super(id, name, enabledByDefault, defaultX, defaultY);
	}

	protected abstract String text(Minecraft client);

	@Override
	public int width(Minecraft client, boolean preview) {
		return client.font.width(text(client)) + 2 * PADDING;
	}

	@Override
	public int height(Minecraft client, boolean preview) {
		return client.font.lineHeight + 2 * PADDING - 1;
	}

	@Override
	public void draw(GuiGraphics graphics, Minecraft client, int x, int y, boolean preview) {
		graphics.fill(x, y, x + width(client, preview), y + height(client, preview), BACKGROUND);
		graphics.drawString(client.font, text(client), x + PADDING, y + PADDING, TEXT);
	}
}
