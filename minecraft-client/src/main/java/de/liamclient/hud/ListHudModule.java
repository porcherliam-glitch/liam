package de.liamclient.hud;

import java.util.List;

import de.liamclient.gui.Draw;
import de.liamclient.gui.Theme;
import de.liamclient.module.HudModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** A headline followed by rows "name - value". */
abstract class ListHudModule extends HudModule {
	record Row(String name, String value, boolean highlighted) {
	}

	private static final int ROW = 14;

	ListHudModule(String id, String name, String description, double defaultX, double defaultY) {
		super(id, name, description, defaultX, defaultY);
	}

	protected abstract String title();

	protected abstract List<Row> rows(Minecraft client);

	protected abstract List<Row> previewRows();

	private List<Row> content(Minecraft client, boolean preview) {
		List<Row> rows = rows(client);
		return rows.isEmpty() && preview ? previewRows() : rows;
	}

	@Override
	public int width(Minecraft client, boolean preview) {
		List<Row> rows = content(client, preview);
		if (rows.isEmpty()) {
			return 0;
		}
		int width = client.font.width(title()) + 14;
		for (Row row : rows) {
			width = Math.max(width, client.font.width(row.name()) + client.font.width(row.value()) + 26);
		}
		return Math.max(width, 70);
	}

	@Override
	public int height(Minecraft client, boolean preview) {
		return 16 + content(client, preview).size() * ROW;
	}

	@Override
	public void draw(GuiGraphics graphics, Minecraft client, int x, int y, boolean preview) {
		int width = width(client, preview);
		Draw.pill(graphics, x, y, width, 15);
		graphics.drawString(client.font, title(), x + 7, y + 4, Theme.accent());
		int rowY = y + 16;
		for (Row row : content(client, preview)) {
			Draw.pill(graphics, x, rowY, width, ROW - 1);
			graphics.drawString(client.font, row.name(), x + 7, rowY + 3, row.highlighted() ? Theme.TEXT : Theme.MUTED);
			graphics.drawString(client.font, row.value(), x + width - 7 - client.font.width(row.value()), rowY + 3,
					row.highlighted() ? Theme.accent() : Theme.MUTED);
			rowY += ROW;
		}
	}
}
