package de.novaclient.ui.setting;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import de.novaclient.setting.ActionSetting;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.setting.Setting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.component.Component;
import de.novaclient.ui.component.Scroller;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.theme.ThemeManager;

/** A rounded box with settings rows below each other. */
public final class SettingsGroup extends Component {
	private final List<SettingRow> rows = new ArrayList<>();
	private String filter = "";

	public SettingsGroup add(Setting<?>... settings) {
		for (Setting<?> setting : settings) {
			rows.add(rowFor(setting));
		}
		return this;
	}

	public SettingsGroup add(SettingRow row) {
		rows.add(row);
		return this;
	}

	private static SettingRow rowFor(Setting<?> setting) {
		return switch (setting) {
			case BoolSetting bool -> new BoolRow(bool);
			case NumberSetting number -> new NumberRow(number);
			case ModeSetting mode -> new ModeRow(mode);
			case ColorSetting color -> new ColorRow(color);
			case TextSetting text -> new TextRow(text);
			case ActionSetting action -> new ActionRow(action);
			default -> throw new IllegalArgumentException("No control for " + setting.getClass());
		};
	}

	/** Shows only rows whose name contains the text. */
	public void filter(String text) {
		filter = text.toLowerCase(Locale.ROOT);
	}

	public List<SettingRow> visibleRows() {
		if (filter.isEmpty()) {
			return rows;
		}
		return rows.stream().filter(row -> row.label().toLowerCase(Locale.ROOT).contains(filter)).toList();
	}

	/** Scrolls a row that is just unfolding into view. */
	public void follow(Scroller scroller, float contentTop) {
		for (SettingRow row : visibleRows()) {
			if (row.isUnfolding()) {
				scroller.reveal(row.y() - contentTop, row.y() + row.preferredHeight() - contentTop + 8);
			}
		}
	}

	/** Row by its name (used by the in-game test). */
	public SettingRow row(String label) {
		return rows.stream().filter(row -> row.label().equals(label)).findFirst().orElseThrow();
	}

	public float preferredHeight() {
		float total = 0;
		for (SettingRow row : visibleRows()) {
			total += row.preferredHeight();
		}
		return total;
	}

	/** Places the box and returns its height. */
	public float layout(float left, float top, float boxWidth) {
		float rowY = top;
		for (SettingRow row : visibleRows()) {
			row.setBounds(left, rowY, boxWidth, row.preferredHeight());
			rowY += row.preferredHeight();
		}
		setBounds(left, top, boxWidth, rowY - top);
		return height;
	}

	@Override
	public void render(UiContext ui) {
		List<SettingRow> visible = visibleRows();
		if (visible.isEmpty()) {
			return;
		}
		Canvas canvas = ui.canvas();
		canvas.rect(x, y, width, height, 11, ThemeManager.SURFACE);
		canvas.outline(x, y, width, height, 11, canvas.hairline(), ThemeManager.LINE);
		for (int i = 0; i < visible.size(); i++) {
			SettingRow row = visible.get(i);
			if (i > 0) {
				canvas.rect(x + 12, row.y(), width - 24, 0.6F, 0, 0x0DFFFFFF);
			}
			row.render(ui);
		}
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		for (SettingRow row : visibleRows()) {
			if (row.mousePressed(ui, mouseX, mouseY, button)) {
				return true;
			}
		}
		return false;
	}
}
