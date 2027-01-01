package de.novaclient.ui.setting;

import de.novaclient.fx.SoundFx;
import de.novaclient.setting.BoolSetting;
import de.novaclient.ui.component.ToggleSwitch;
import de.novaclient.ui.component.UiContext;

final class BoolRow extends SettingRow {
	private final BoolSetting setting;
	private final ToggleSwitch toggle;

	BoolRow(BoolSetting setting) {
		super(setting.name());
		this.setting = setting;
		this.toggle = new ToggleSwitch(setting::on, this::flip);
	}

	private void flip() {
		SoundFx.menu("click");
		setting.set(!setting.on());
		changed();
	}

	@Override
	public float preferredHeight() {
		return 38;
	}

	@Override
	protected float labelWidth() {
		return width - 2 * PADDING - ToggleSwitch.WIDTH - 10;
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
		toggle.place(x + width - PADDING, y + height / 2);
		toggle.render(ui);
	}

	@Override
	protected boolean pressControl(UiContext ui, double mouseX, double mouseY, int button) {
		return toggle.mousePressed(ui, mouseX, mouseY, button);
	}

	@Override
	public void activate(UiContext ui) {
		flip();
	}

	@Override
	public boolean adjust(UiContext ui, int direction) {
		if (setting.on() != direction > 0) {
			flip();
		}
		return true;
	}
}
