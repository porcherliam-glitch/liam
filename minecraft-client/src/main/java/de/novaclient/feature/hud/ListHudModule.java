package de.novaclient.feature.hud;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import de.novaclient.module.HudModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.ModuleIcons;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

/** A headline followed by rows: picture, name, value and a little bar. Rows slide in and out. */
abstract class ListHudModule extends HudModule {
	/**
	 * @param picture a {@link PlayerSkin}, the {@link Identifier} of a sprite, the name of an icon, or null
	 * @param share 0 to 1 for a bar below the row, negative for none
	 * @param color of bar and value, 0 for the theme
	 */
	record Row(String name, String value, boolean highlighted, Object picture, float share, int color) {
		Row(String name, String value, boolean highlighted) {
			this(name, value, highlighted, null, -1, 0);
		}
	}

	private static final class Line {
		private Row row;
		private final Anim visible = new Anim(0);
		private final Anim place = new Anim(-1);
		private final Anim share = new Anim(-1);
	}

	private static final float SIZE = 11;
	private final BoolSetting showTitle = bool("show_title", "Überschrift zeigen", true);
	private final BoolSetting right = bool("right", "Namen in der Farbe des Themas", false);
	private final BoolSetting pictures = bool("pictures", "Bilder zeigen", true);
	private final BoolSetting bars = bool("bars", "Kleine Balken zeigen", true);
	private final BoolSetting tight = bool("tight", "Enge Zeilen", false);
	private final NumberSetting most = number("most", "Höchstens so viele Zeilen", 12, 1, 30, 1);
	private final String title;
	private final Map<String, Line> lines = new LinkedHashMap<>();
	private final Anim wide = new Anim(0);
	private long updated = -1;

	ListHudModule(String id, String name, String title, String description, double defaultX, double defaultY) {
		super(id, name, description, defaultX, defaultY, true);
		this.title = title;
	}

	protected abstract List<Row> rows(Minecraft client);

	protected abstract List<Row> previewRows();

	private float rowHeight() {
		return tight.on() ? 16.5F : 20;
	}

	/** Once per picture: new rows begin to appear, old ones to vanish. */
	private void update(Minecraft client, boolean preview) {
		if (updated == AnimationManager.frame()) {
			return;
		}
		updated = AnimationManager.frame();
		List<Row> rows = rows(client);
		rows = rows.isEmpty() && preview ? previewRows() : rows;
		rows = rows.size() > most.asInt() ? rows.subList(0, most.asInt()) : rows;
		Set<String> names = new HashSet<>();
		float place = 0;
		for (Row row : rows) {
			Line line = lines.computeIfAbsent(row.name(), key -> new Line());
			names.add(row.name());
			line.row = row;
			if (line.place.get() < 0) {
				line.place.set(place);
			}
			line.place.glide(place, Anim.NORMAL);
			line.visible.to(1, Anim.NORMAL);
			if (row.share() >= 0) {
				if (line.share.get() < 0) {
					line.share.set(row.share());
				}
				line.share.glide(row.share(), Anim.SLOW);
			}
			place += rowHeight();
		}
		lines.entrySet().removeIf(entry -> !names.contains(entry.getKey()) && entry.getValue().visible.to(0, Anim.NORMAL) <= 0.01F);
	}

	private float titleHeight() {
		return showTitle.on() ? 29 : 5;
	}

	private float pictureWidth(Row row) {
		return pictures.on() && row.picture() != null ? 20 : 0;
	}

	@Override
	public final float width(Minecraft client, boolean preview) {
		update(client, preview);
		if (lines.isEmpty()) {
			wide.set(0);
			return 0;
		}
		float width = showTitle.on() ? 60 + UiFont.SEMIBOLD.width(title, 11.5F) : 90;
		for (Line line : lines.values()) {
			width = Math.max(width, UiFont.SEMIBOLD.width(line.row.name(), SIZE) + UiFont.SEMIBOLD.width(line.row.value(), SIZE - 1) + pictureWidth(line.row) + 42);
		}
		if (wide.get() == 0) {
			wide.set(width);
		}
		return wide.glide(width, Anim.NORMAL);
	}

	@Override
	public final float height(Minecraft client, boolean preview) {
		update(client, preview);
		float rows = 0;
		for (Line line : lines.values()) {
			rows += Anim.easeOut(line.visible.get()) * rowHeight();
		}
		return titleHeight() + rows + 5;
	}

	@Override
	public final void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		plate(canvas, 0, 0, width, height, 11);
		if (showTitle.on()) {
			tile(canvas, ModuleIcons.of(this), 7, 6, 18, ThemeManager.accent(0));
			canvas.textCentered(UiFont.SEMIBOLD, 11.5F, title, 31, 15, ThemeManager.TEXT);
			String count = String.valueOf(lines.size());
			float badge = Math.max(15, UiFont.SEMIBOLD.width(count, 9) + 9);
			canvas.rect(width - badge - 8, 7.5F, badge, 15, 7.5F, Colors.fade(ThemeManager.accent(0), 0.24F));
			canvas.textMiddle(UiFont.SEMIBOLD, 9, count, width - 8 - badge / 2, 15, Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.5F));
			canvas.gradientX(9, 27.5F, width - 18, 1, 0, Colors.fade(ThemeManager.accent(0), 0.6F), Colors.fade(ThemeManager.accent(1), 0));
		}
		for (Line line : lines.values()) {
			drawLine(canvas, line, width);
		}
		// Pictures of the game at the end, so that the drawing is split only once.
		if (pictures.on()) {
			for (Line line : lines.values()) {
				float y = titleHeight() + 1 + line.place.get() + rowHeight() / 2;
				if (line.visible.get() > 0.6F) {
					if (line.row.picture() instanceof PlayerSkin skin) {
						canvas.face(skin, 10, y - 6.5F, 13);
					} else if (line.row.picture() instanceof Identifier sprite) {
						canvas.sprite(sprite, 9, y - 8, 16, 16);
					}
				}
			}
		}
	}

	private void drawLine(Canvas canvas, Line line, float width) {
		Row row = line.row;
		float visible = Anim.easeOut(line.visible.get());
		float y = titleHeight() + 1 + line.place.get() + rowHeight() / 2;
		int accent = row.color() != 0 ? row.color() : ThemeManager.accent(0.3F);
		canvas.save();
		canvas.opacity(visible);
		canvas.translate((relativeX() > 0.5 ? 1 : -1) * (1 - visible) * 18, 0);
		if (row.picture() instanceof String icon && pictures.on()) {
			canvas.icon(icon, 16.5F, y, 12.5F, row.highlighted() ? Colors.mix(accent, 0xFFFFFFFF, 0.3F) : ThemeManager.FAINT);
		}
		float x = 10 + pictureWidth(row);
		canvas.textCentered(row.highlighted() ? UiFont.SEMIBOLD : UiFont.MEDIUM, SIZE, row.name(), x, y, !row.highlighted() ? ThemeManager.MUTED : right.on() ? Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.3F) : ThemeManager.TEXT);
		if (!row.value().isEmpty()) {
			float value = UiFont.SEMIBOLD.width(row.value(), SIZE - 1);
			if (row.highlighted()) {
				canvas.rect(width - value - 15, y - 7, value + 9, 14, 5, Colors.fade(accent, 0.17F));
			} else {
				canvas.outline(width - value - 15, y - 7, value + 9, 14, 5, canvas.hairline(), 0x16FFFFFF);
			}
			canvas.textRight(UiFont.SEMIBOLD, SIZE - 1, row.value(), width - 10.5F, y, row.highlighted() ? Colors.mix(accent, 0xFFFFFFFF, 0.4F) : ThemeManager.FAINT);
		}
		if (bars.on() && row.share() >= 0) {
			float wideBar = width - 20;
			canvas.rect(10, y + rowHeight() / 2 - 2.2F, wideBar, 1.5F, 0.75F, 0x16FFFFFF);
			canvas.rect(10, y + rowHeight() / 2 - 2.2F, Math.max(1.5F, wideBar * Math.min(1, line.share.get())), 1.5F, 0.75F, Colors.fade(accent, 0.9F));
		}
		canvas.restore();
	}
}
