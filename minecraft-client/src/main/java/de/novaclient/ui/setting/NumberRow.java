package de.novaclient.ui.setting;

import de.novaclient.fx.SoundFx;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.component.TextField;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;

/** A slider with a number field: drag, or click the number and type. */
final class NumberRow extends SettingRow {
	private static final float FIELD_WIDTH = 50;

	private final NumberSetting setting;
	private final TextField field;
	private final Anim position;
	private final Anim knob = new Anim(0);
	private boolean dragging;

	NumberRow(NumberSetting setting) {
		super(setting.name());
		this.setting = setting;
		this.position = new Anim((float) setting.fraction());
		this.field = new TextField(10.5F, 7).centered().filter(text -> text.matches("-?\\d*[.,]?\\d*"));
		field.onLeave(this::readField).onSubmit(text -> {
			readField();
			field.setText(setting.display());
		});
	}

	private void readField() {
		try {
			double before = setting.get();
			setting.set(Double.parseDouble(field.text().replace(',', '.')));
			if (setting.get() != before) {
				changed();
			}
		} catch (NumberFormatException exception) {
			// Empty or half a number: keep the old value.
		}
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
		return width - 2 * PADDING - FIELD_WIDTH - 10;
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
		if (!field.isFocused()) {
			field.setText(setting.display());
		}
		field.setBounds(x + width - PADDING - FIELD_WIDTH, y + 8, FIELD_WIDTH, 20);
		field.render(ui);
		float trackX = x + PADDING;
		float trackY = y + 40;
		boolean over = dragging || ui.isOver(trackX - 4, trackY - 8, trackWidth() + 8, 16);
		if (over) {
			ui.hand();
		}
		float grow = knob.to(over, Anim.FAST);
		float progress = position.to((float) setting.fraction(), dragging ? 40 : Anim.NORMAL);
		canvas.rect(trackX, trackY - 2, trackWidth(), 4, 2, 0xFF2A2D3E);
		float filled = progress * trackWidth();
		canvas.shadow(trackX, trackY - 2, filled, 4, 2, 5, Colors.fade(ThemeManager.accent(0), 0.25F + 0.25F * grow));
		canvas.gradientX(trackX, trackY - 2, filled, 4, 2, ThemeManager.accent(0), ThemeManager.accent(0.7F));
		// A small mark shows where the slider stood at first
		if (setting.isModified()) {
			float first = (float) ((setting.standard() - setting.min()) / (setting.max() - setting.min())) * trackWidth();
			canvas.rect(trackX + first - 0.75F, trackY - 5, 1.5F, 10, 0.75F, 0x70FFFFFF);
		}
		float radius = 5.5F + grow;
		canvas.shadow(trackX + filled - 4, trackY - 4, 8, 8, 4, 8, Colors.fade(ThemeManager.primary(), 0.35F + 0.4F * grow));
		canvas.circle(trackX + filled, trackY, radius, 0xFFFFFFFF);
		canvas.circle(trackX + filled, trackY, radius - 2.6F, ThemeManager.accent(0.7F * progress));
	}

	@Override
	protected boolean pressControl(UiContext ui, double mouseX, double mouseY, int button) {
		if (field.mousePressed(ui, mouseX, mouseY, button)) {
			field.focus(ui, true);
			// Everything is selected now; a trembling hand must not change that.
			ui.capture(null);
			return true;
		}
		if (mouseY < y + 30) {
			return false;
		}
		if (button == 1) {
			setting.reset();
			changed();
			return true;
		}
		dragging = true;
		ui.capture(this);
		mouseDragged(ui, mouseX, mouseY);
		return true;
	}

	@Override
	public void mouseDragged(UiContext ui, double mouseX, double mouseY) {
		double before = setting.get();
		setting.setFraction((mouseX - x - PADDING) / trackWidth());
		if (setting.get() != before) {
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
		field.focus(ui, true);
	}

	@Override
	public boolean adjust(UiContext ui, int direction) {
		setting.set(setting.get() + direction * setting.step());
		changed();
		return true;
	}
}
