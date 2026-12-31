package de.novaclient.feature.hud;

import de.novaclient.module.HudModule;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;

/** A display with an icon and a single line of text. */
abstract class TextHudModule extends HudModule {
	private static final float SIZE = 12;
	/** The width grows in steps, so that changing numbers do not make the box tremble. */
	private static final float STEP = 6;

	private final Icon icon;

	TextHudModule(String id, String name, String description, Icon icon, double defaultX, double defaultY, boolean on) {
		super(id, name, description, defaultX, defaultY, on);
		this.icon = icon;
	}

	protected abstract String text(Minecraft client);

	@Override
	public final float width(Minecraft client, boolean preview) {
		return 36 + (float) Math.ceil(UiFont.SEMIBOLD.width(text(client), SIZE) / STEP) * STEP;
	}

	@Override
	public final float height(Minecraft client, boolean preview) {
		return 25;
	}

	@Override
	public final void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		plate(canvas, 0, 0, width, height, 8);
		canvas.icon(icon, 16, height / 2, 14, ThemeManager.accent(0));
		canvas.textCentered(UiFont.SEMIBOLD, SIZE, text(client), 27, height / 2, ThemeManager.TEXT);
	}
}
