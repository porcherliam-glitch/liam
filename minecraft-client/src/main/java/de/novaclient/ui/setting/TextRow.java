package de.novaclient.ui.setting;

import de.novaclient.setting.TextSetting;
import de.novaclient.ui.component.TextField;
import de.novaclient.ui.component.UiContext;

/** Name above a wide text field. */
final class TextRow extends SettingRow {
	private final TextSetting setting;
	private final TextField field;

	TextRow(TextSetting setting) {
		super(setting.name());
		this.setting = setting;
		this.field = new TextField(11, 200).placeholder(setting.hint()).onChange(text -> {
			setting.set(text);
			changed();
		});
		field.setText(setting.get());
	}

	@Override
	public float preferredHeight() {
		return 62;
	}

	@Override
	protected float labelY() {
		return y + 16;
	}

	@Override
	protected float labelWidth() {
		return width - 2 * PADDING;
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
		if (!field.isFocused() && !field.text().equals(setting.get())) {
			field.setText(setting.get());
		}
		field.setBounds(x + PADDING, y + 29, width - 2 * PADDING, 25);
		field.render(ui);
	}

	@Override
	protected boolean pressControl(UiContext ui, double mouseX, double mouseY, int button) {
		return field.mousePressed(ui, mouseX, mouseY, button);
	}

	@Override
	public void activate(UiContext ui) {
		field.focus(ui, true);
	}

	@Override
	public boolean adjust(UiContext ui, int direction) {
		return false;
	}
}
