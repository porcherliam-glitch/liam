package de.novaclient.ui.component;

import java.util.List;

import de.novaclient.config.ConfigException;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** A question in the middle of the screen, optionally with a text field. */
public final class Dialog extends Overlay {
	public interface Action {
		/** Throwing shows the message in the dialog and keeps it open. */
		void run(String text) throws ConfigException;
	}

	private static final float WIDTH = 330;

	private final String title;
	private final List<String> lines;
	private final Icon icon;
	private final boolean danger;
	private final Action action;
	private final TextField field;
	private final Button confirm;
	private final Button cancel;
	private String error;
	private boolean started;
	private UiContext context;

	private Dialog(String title, String text, String button, Icon icon, boolean danger, TextField field, Action action) {
		this.title = title;
		this.lines = UiFont.MEDIUM.wrap(text, 11, WIDTH - 40, 4);
		this.icon = icon;
		this.danger = danger;
		this.field = field;
		this.action = action;
		this.confirm = new Button(null, button, danger ? Button.Style.DANGER : Button.Style.PRIMARY, this::confirm);
		this.cancel = new Button(null, "Abbrechen", Button.Style.NORMAL, () -> close(context));
	}

	public static Dialog question(String title, String text, String button, boolean danger, Action action) {
		return new Dialog(title, text, button, danger ? Icon.WARNING : Icon.INFO, danger, null, action);
	}

	public static Dialog input(String title, String text, String button, Icon icon, String value, Action action) {
		TextField field = new TextField(12, 24).placeholder("Name");
		field.setText(value);
		Dialog dialog = new Dialog(title, text, button, icon, false, field, action);
		field.onChange(changed -> dialog.error = null).onSubmit(submitted -> dialog.confirm());
		return dialog;
	}

	private void confirm() {
		try {
			action.run(field == null ? "" : field.text());
			close(context);
		} catch (ConfigException exception) {
			error = exception.getMessage();
		}
	}

	/** The confirming button (used by the in-game test). */
	public Button confirmButton() {
		return confirm;
	}

	@Override
	public void render(UiContext ui) {
		context = ui;
		Canvas canvas = ui.canvas();
		if (!started && field != null) {
			field.focus(ui, true);
		}
		started = true;
		float fade = fade();
		float screenWidth = ui.screen().screenWidth();
		float screenHeight = ui.screen().screenHeight();
		float boxHeight = 66 + lines.size() * 15 + (field == null ? 8 : 42) + (error == null ? 0 : 18) + 44;
		setBounds((screenWidth - WIDTH) / 2, (screenHeight - boxHeight) / 2, WIDTH, boxHeight);

		canvas.save();
		canvas.opacity(fade);
		canvas.rect(0, 0, screenWidth, screenHeight, 0, 0x8C05060A);
		canvas.scale(0.94F + 0.06F * Anim.easeOut(fade), x + width / 2, y + height / 2);
		canvas.shadow(x, y + 14, width, height, 16, 36, 0xB0000000);
		int color = danger ? ThemeManager.ERROR : ThemeManager.primary();
		canvas.shadow(x + 20, y + 10, width - 40, height - 20, 16, 50, Colors.fade(color, 0.22F));
		canvas.rect(x, y, width, height, 16, ThemeManager.raised());
		canvas.spot(x, y, width, height, 16, 0, x + 35, y + 33, 170, Colors.fade(color, 0.20F));
		canvas.outlineGradient(x, y, width, height, 16, canvas.hairline(), Colors.fade(color, 0.7F), ThemeManager.LINE_STRONG);
		float beat = 0.5F + 0.5F * (float) Math.sin(AnimationManager.time() * 3);
		canvas.outline(x + 20 - 3 * beat, y + 18 - 3 * beat, 30 + 6 * beat, 30 + 6 * beat, 10 + 3 * beat, 1, Colors.fade(color, 0.5F * (1 - beat)));
		canvas.rect(x + 20, y + 18, 30, 30, 10, Colors.fade(color, 0.16F));
		canvas.icon(icon, x + 35, y + 33, 17, color);
		canvas.textCentered(UiFont.SEMIBOLD, 14, title, x + 60, y + 33, ThemeManager.TEXT);
		float line = y + 66;
		for (String text : lines) {
			canvas.textCentered(UiFont.MEDIUM, 11, text, x + 20, line, ThemeManager.MUTED);
			line += 15;
		}
		if (field != null) {
			field.setBounds(x + 20, line, width - 40, 30);
			field.render(ui);
			line += 42;
		}
		if (error != null) {
			canvas.textCentered(UiFont.MEDIUM, 10, UiFont.MEDIUM.fit(error, 10, width - 40), x + 20, line, ThemeManager.ERROR);
		}
		float left = confirm.placeRight(x + width - 18, y + height - 44, 28);
		cancel.placeRight(left - 8, y + height - 44, 28);
		cancel.render(ui);
		confirm.render(ui);
		canvas.restore();
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		return confirm.mousePressed(ui, mouseX, mouseY, button) || cancel.mousePressed(ui, mouseX, mouseY, button)
				|| field != null && field.mousePressed(ui, mouseX, mouseY, button);
	}

	@Override
	public boolean keyPressed(UiContext ui, KeyEvent event) {
		if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
			confirm();
			return true;
		}
		return false;
	}
}
