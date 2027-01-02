package de.novaclient.ui.setting;

import de.novaclient.setting.ModeSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;

/** A dropdown menu. */
final class ModeRow extends SettingRow {
	private static final float BOX_HEIGHT = 25;

	private final ModeSetting setting;
	private final Anim hover = new Anim(0);
	private DropdownList list;

	ModeRow(ModeSetting setting) {
		super(setting.name());
		this.setting = setting;
	}

	@Override
	public float preferredHeight() {
		return 42;
	}

	private float boxWidth() {
		return Math.min(128, width * 0.5F);
	}

	@Override
	protected float labelWidth() {
		return width - 2 * PADDING - boxWidth() - 10;
	}

	@Override
	protected boolean isModified() {
		return setting.isModified();
	}

	@Override
	protected void reset() {
		setting.reset();
	}

	@Override
	protected void renderControl(UiContext ui) {
		Canvas canvas = ui.canvas();
		float boxX = x + width - PADDING - boxWidth();
		float boxY = y + (height - BOX_HEIGHT) / 2;
		boolean over = ui.isOver(boxX, boxY, boxWidth(), BOX_HEIGHT);
		boolean open = list != null && !list.closed();
		if (over) {
			ui.hand();
		}
		float glow = hover.to(over || open, Anim.FAST);
		canvas.rect(boxX, boxY, boxWidth(), BOX_HEIGHT, 8, Colors.mix(ThemeManager.SURFACE, ThemeManager.SURFACE_HOVER, glow));
		canvas.outline(boxX, boxY, boxWidth(), BOX_HEIGHT, 8, canvas.hairline(),
				open ? ThemeManager.primary() : Colors.mix(ThemeManager.LINE, ThemeManager.LINE_STRONG, glow));
		String text = UiFont.MEDIUM.fit(setting.get(), 11, boxWidth() - 32);
		canvas.textCentered(UiFont.MEDIUM, 11, text, boxX + 9, y + height / 2, ThemeManager.TEXT);
		canvas.icon(open ? Icon.CHEVRON_UP : Icon.CHEVRON_DOWN, boxX + boxWidth() - 12, y + height / 2, 12, ThemeManager.MUTED);
	}

	@Override
	protected boolean pressControl(UiContext ui, double mouseX, double mouseY, int button) {
		if (mouseX < x + width - PADDING - boxWidth()) {
			return false;
		}
		if (button == 1) {
			adjust(ui, 1);
		} else {
			activate(ui);
		}
		return true;
	}

	@Override
	public void activate(UiContext ui) {
		list = new DropdownList(setting, x + width - PADDING - boxWidth(), y + (height - BOX_HEIGHT) / 2, boxWidth(), BOX_HEIGHT);
		ui.screen().open(list);
	}

	@Override
	public boolean adjust(UiContext ui, int direction) {
		setting.cycle(direction);
		changed();
		return true;
	}
}
