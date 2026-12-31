package de.novaclient.ui.setting;

import de.novaclient.NovaClient;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.component.Component;
import de.novaclient.ui.component.KeyTarget;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;

/** One line in a settings box: name on the left, control on the right, small reset arrow when changed. */
public abstract class SettingRow extends Component implements KeyTarget {
	protected static final float PADDING = 12;
	protected static final float SIZE = 11.5F;

	private final String label;
	private final Anim reset = new Anim(0);
	private final Anim hover = new Anim(0);
	private float resetX;
	private float resetY;

	protected SettingRow(String label) {
		this.label = label;
	}

	public final String label() {
		return label;
	}

	/** May change while a row opens. */
	public abstract float preferredHeight();

	protected abstract boolean isModified();

	protected abstract void reset();

	protected abstract void renderControl(UiContext ui);

	/** Space for the name, so that it never runs into the control. */
	protected abstract float labelWidth();

	/** Vertical middle of the name. */
	protected float labelY() {
		return y + preferredHeight() / 2;
	}

	protected abstract boolean pressControl(UiContext ui, double mouseX, double mouseY, int button);

	@Override
	public final Component area() {
		return this;
	}

	protected static void changed() {
		NovaClient.config().changed();
	}

	@Override
	public final void render(UiContext ui) {
		Canvas canvas = ui.canvas();
		boolean over = ui.isOver(this);
		float glow = hover.to(over, Anim.FAST);
		if (glow > 0) {
			canvas.rect(x + 3, y + 2, width - 6, height - 4, 7, Colors.fade(0x07FFFFFF, glow));
		}
		boolean modified = isModified();
		float space = labelWidth() - (modified ? 18 : 0);
		String text = UiFont.MEDIUM.fit(label, SIZE, space);
		canvas.textCentered(UiFont.MEDIUM, SIZE, text, x + PADDING, labelY(), Colors.mix(0xFFCDCEDC, ThemeManager.TEXT, glow));
		if (!text.equals(label) && over) {
			ui.tooltip(label);
		}
		float visible = reset.to(modified, Anim.FAST);
		resetX = x + PADDING + UiFont.MEDIUM.width(text, SIZE) + 11;
		resetY = labelY();
		if (visible > 0) {
			boolean overReset = ui.isOver(resetX - 8, resetY - 8, 16, 16);
			if (overReset) {
				ui.hand();
				ui.tooltip("Auf Standard zurücksetzen");
			}
			canvas.icon(Icon.RESET, resetX, resetY, 11, Colors.fade(overReset ? ThemeManager.TEXT : ThemeManager.FAINT, visible));
		}
		renderControl(ui);
	}

	@Override
	public final boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		if (!contains(mouseX, mouseY)) {
			return false;
		}
		if (isModified() && Math.abs(mouseX - resetX) <= 8 && Math.abs(mouseY - resetY) <= 8) {
			reset();
			changed();
			return true;
		}
		return pressControl(ui, mouseX, mouseY, button);
	}

	/** True while the row is unfolding and should be scrolled into view. */
	public boolean isUnfolding() {
		return false;
	}

	/** Middle of the reset arrow (used by the in-game test). */
	public float[] resetCenter() {
		return new float[] {resetX, resetY};
	}
}
