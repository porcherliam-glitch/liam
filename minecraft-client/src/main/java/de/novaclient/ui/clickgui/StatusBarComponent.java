package de.novaclient.ui.clickgui;

import de.novaclient.Modules;
import de.novaclient.NovaClient;
import de.novaclient.module.Module;
import de.novaclient.ui.component.Component;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;

/** Lower edge of the window: profile, save state, hints and numbers. */
final class StatusBarComponent extends Component {
	static final float HEIGHT = 28;
	private static final float SIZE = 9.5F;

	private final ClickGuiScreen screen;

	StatusBarComponent(ClickGuiScreen screen) {
		this.screen = screen;
	}

	@Override
	public void render(UiContext ui) {
		Canvas canvas = ui.canvas();
		canvas.corners(Canvas.BOTTOM_RIGHT);
		canvas.rect(x, y, width, height, ThemeManager.radius(), Colors.fade(ThemeManager.raised(), 0.5F));
		canvas.corners(Canvas.ALL);
		canvas.rect(x, y, width, 0.6F, 0, ThemeManager.LINE);
		float middle = y + height / 2;
		boolean unsaved = NovaClient.config().hasUnsavedChanges();
		int color = unsaved ? ThemeManager.WARNING : ThemeManager.SUCCESS;
		canvas.shadow(x + 16, middle - 3, 6, 6, 3, 5, Colors.fade(color, 0.6F));
		canvas.circle(x + 19, middle, 2.6F, color);
		float text = x + 28;
		text += canvas.textCentered(UiFont.SEMIBOLD, SIZE, NovaClient.config().activeProfile(), text, middle, 0xFFCDCEDC) + 6;
		text += canvas.textCentered(UiFont.MEDIUM, SIZE, unsaved ? "Änderungen offen" : "Gespeichert", text, middle, ThemeManager.FAINT);

		// Counted like the category pages do.
		long active = Modules.all().stream().filter(Module::isEnabled).count();
		String numbers = active + (active == 1 ? " Modul aktiv" : " Module aktiv") + "   ·   " + Minecraft.getInstance().getFps() + " FPS   ·   Minecraft 1.21.11";
		String right = screen.usesKeyboard() ? screen.keyboardHint() : numbers;
		float space = x + width - 18 - text - 16;
		canvas.textRight(UiFont.MEDIUM, SIZE, UiFont.MEDIUM.fit(right, SIZE, space), x + width - 18, middle, ThemeManager.MUTED);
	}
}
