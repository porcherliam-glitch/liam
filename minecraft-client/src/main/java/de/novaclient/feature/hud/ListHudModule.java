package de.novaclient.feature.hud;

import java.util.List;

import de.novaclient.module.HudModule;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;

/** A headline followed by rows "name - value". */
abstract class ListHudModule extends HudModule {
	record Row(String name, String value, boolean highlighted) {
	}

	private static final float TITLE = 26;
	private static final float ROW = 19;
	private static final float SIZE = 11;

	private final Icon icon;
	private final String title;

	ListHudModule(String id, String name, String title, String description, Icon icon, double defaultX, double defaultY) {
		super(id, name, description, defaultX, defaultY, true);
		this.icon = icon;
		this.title = title;
	}

	protected abstract List<Row> rows(Minecraft client);

	protected abstract List<Row> previewRows();

	private List<Row> content(Minecraft client, boolean preview) {
		List<Row> rows = rows(client);
		return rows.isEmpty() && preview ? previewRows() : rows;
	}

	@Override
	public final float width(Minecraft client, boolean preview) {
		List<Row> rows = content(client, preview);
		if (rows.isEmpty()) {
			return 0;
		}
		float width = 112;
		for (Row row : rows) {
			width = Math.max(width, UiFont.MEDIUM.width(row.name(), SIZE) + UiFont.SEMIBOLD.width(row.value(), SIZE - 1) + 40);
		}
		return width;
	}

	@Override
	public final float height(Minecraft client, boolean preview) {
		return TITLE + content(client, preview).size() * ROW + 5;
	}

	@Override
	public final void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		plate(canvas, 0, 0, width, height, 9);
		canvas.icon(icon, 16, TITLE / 2 + 1, 13, ThemeManager.accent(0));
		canvas.textCentered(UiFont.SEMIBOLD, 11.5F, title, 27, TITLE / 2 + 1, ThemeManager.TEXT);
		canvas.gradientX(9, TITLE - 1, width - 18, 1, 0, Colors.fade(ThemeManager.accent(0), 0.6F), Colors.fade(ThemeManager.accent(1), 0));
		float y = TITLE + 1 + ROW / 2;
		for (Row row : content(client, preview)) {
			canvas.textCentered(UiFont.MEDIUM, SIZE, row.name(), 10, y, row.highlighted() ? ThemeManager.TEXT : ThemeManager.MUTED);
			canvas.textRight(UiFont.SEMIBOLD, SIZE - 1, row.value(), width - 10, y,
					row.highlighted() ? Colors.mix(ThemeManager.accent(0.3F), 0xFFFFFFFF, 0.25F) : ThemeManager.FAINT);
			y += ROW;
		}
	}
}
