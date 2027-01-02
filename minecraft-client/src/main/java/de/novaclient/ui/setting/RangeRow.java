package de.novaclient.ui.setting;

import de.novaclient.fx.SoundFx;
import de.novaclient.setting.RangeSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;

/** A slider with two knobs. */
final class RangeRow extends SettingRow {
	private final RangeSetting setting;
	private final Anim low;
	private final Anim high;
	private final Anim glow = new Anim(0);
	private boolean dragging;
	private boolean upper;

	RangeRow(RangeSetting setting) {
		super(setting.name());
		this.setting = setting;
		low = new Anim((float) setting.fraction(false));
		high = new Anim((float) setting.fraction(true));
	}

	@Override
	public float preferredHeight() {
		return 54;
	}

	@Override
	protected float labelY() {
		return y + 18;
	}

	@Override
	protected float labelWidth() {
		return width - 2 * PADDING - UiFont.SEMIBOLD.width(setting.display(), 11) - 10;
	}

	@Override
	protected boolean isModified() {
		return setting.isModified();
	}

	@Override
	protected void reset() {
		setting.reset();
	}

	private float trackWidth() {
		return width - 2 * PADDING;
	}

	@Override
	protected void renderControl(UiContext ui) {
		Canvas canvas = ui.canvas();
		String text = setting.display();
		canvas.textCentered(UiFont.SEMIBOLD, 11, text, x + width - PADDING - UiFont.SEMIBOLD.width(text, 11), y + 18, ThemeManager.TEXT);
		float trackX = x + PADDING;
		float trackY = y + 40;
		boolean over = dragging || ui.isOver(trackX - 4, trackY - 8, trackWidth() + 8, 16);
		if (over) {
			ui.hand();
		}
		float grow = glow.to(over, Anim.FAST);
		float from = trackX + low.to((float) setting.fraction(false), dragging ? 40 : Anim.NORMAL) * trackWidth();
		float to = trackX + high.to((float) setting.fraction(true), dragging ? 40 : Anim.NORMAL) * trackWidth();
		canvas.rect(trackX, trackY - 2, trackWidth(), 4, 2, 0xFF2A2D3E);
		canvas.gradientX(from, trackY - 2, to - from, 4, 2, ThemeManager.accent(0), ThemeManager.accent(0.7F));
		for (float knob : new float[] {from, to}) {
			float radius = 5.5F + grow;
			canvas.shadow(knob - 4, trackY - 4, 8, 8, 4, 8, Colors.fade(ThemeManager.primary(), 0.35F + 0.4F * grow));
			canvas.circle(knob, trackY, radius, 0xFFFFFFFF);
			canvas.circle(knob, trackY, radius - 2.6F, ThemeManager.accent(0.7F * (knob - trackX) / trackWidth()));
		}
	}

	@Override
	protected boolean pressControl(UiContext ui, double mouseX, double mouseY, int button) {
		if (mouseY < y + 30) {
			return false;
		}
		double at = (mouseX - x - PADDING) / trackWidth();
		double toLow = Math.abs(at - setting.fraction(false));
		double toHigh = Math.abs(at - setting.fraction(true));
		// The nearer knob; if both are at the same place the one that can move there
		upper = toHigh < toLow || toHigh == toLow && at > setting.fraction(true);
		dragging = true;
		ui.capture(this);
		mouseDragged(ui, mouseX, mouseY);
		return true;
	}

	@Override
	public void mouseDragged(UiContext ui, double mouseX, double mouseY) {
		RangeSetting.Range before = setting.get();
		setting.setFraction(upper, (mouseX - x - PADDING) / trackWidth());
		if (!setting.get().equals(before)) {
			SoundFx.menuTick();
		}
	}

	@Override
	public void mouseReleased(UiContext ui, double mouseX, double mouseY) {
		dragging = false;
		changed();
	}

	@Override
	public void activate(UiContext ui) {
		upper = !upper;
	}

	@Override
	public boolean adjust(UiContext ui, int direction) {
		if (upper) {
			setting.set(setting.low(), Math.max(setting.low(), setting.high() + direction * setting.step()));
		} else {
			setting.set(Math.min(setting.high(), setting.low() + direction * setting.step()), setting.high());
		}
		changed();
		return true;
	}
}
