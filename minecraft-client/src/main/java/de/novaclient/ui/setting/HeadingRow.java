package de.novaclient.ui.setting;

import java.util.Locale;

import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;

/** A small title with a line of light, which separates groups of settings. */
final class HeadingRow extends SettingRow {
	private final String title;

	HeadingRow(String title) {
		super("");
		this.title = title.toUpperCase(Locale.ROOT);
	}

	String title() {
		return title;
	}

	@Override
	public float preferredHeight() {
		return 32;
	}

	@Override
	protected float labelWidth() {
		return 0;
	}

	@Override
	protected boolean isModified() {
		return false;
	}

	@Override
	protected void reset() {
	}

	@Override
	protected void renderControl(UiContext ui) {
		Canvas canvas = ui.canvas();
		float middle = y + 19;
		canvas.textCentered(UiFont.SEMIBOLD, 9.5F, title, x + PADDING, middle, Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.25F));
		float start = x + PADDING + UiFont.SEMIBOLD.width(title, 9.5F) + 9;
		canvas.gradientX(start, middle - 0.5F, Math.max(0, x + width - PADDING - start), 1, 0, Colors.fade(ThemeManager.accent(0), 0.45F), Colors.fade(ThemeManager.accent(1), 0));
	}

	@Override
	protected boolean pressControl(UiContext ui, double mouseX, double mouseY, int button) {
		return false;
	}

	@Override
	public void activate(UiContext ui) {
	}

	@Override
	public boolean adjust(UiContext ui, int direction) {
		return false;
	}
}
