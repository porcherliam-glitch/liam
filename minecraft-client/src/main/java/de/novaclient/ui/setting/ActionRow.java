package de.novaclient.ui.setting;

import de.novaclient.setting.ActionSetting;
import de.novaclient.ui.component.Button;
import de.novaclient.ui.component.UiContext;

/** A row that is one wide button. */
final class ActionRow extends SettingRow {
	private final Button button;

	ActionRow(ActionSetting setting) {
		super("");
		this.button = new Button(null, setting.name(), Button.Style.NORMAL, setting::run);
	}

	@Override
	public float preferredHeight() {
		return 42;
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
		button.setBounds(x + PADDING, y + 7, width - 2 * PADDING, 28);
		button.render(ui);
	}

	@Override
	protected boolean pressControl(UiContext ui, double mouseX, double mouseY, int pressed) {
		return button.mousePressed(ui, mouseX, mouseY, pressed);
	}

	@Override
	public void activate(UiContext ui) {
		button.activate(ui);
	}

	@Override
	public boolean adjust(UiContext ui, int direction) {
		return false;
	}
}
