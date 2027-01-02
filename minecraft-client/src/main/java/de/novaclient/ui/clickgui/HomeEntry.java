package de.novaclient.ui.clickgui;

import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.component.Component;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;

/** The way to the start page, above the categories. */
final class HomeEntry extends Component {
	private final MenuState state;
	private final Anim hover = new Anim(0);
	private final Anim chosen = new Anim(0);

	HomeEntry(MenuState state) {
		this.state = state;
	}

	boolean chosen() {
		return state.showsHome();
	}

	@Override
	public void render(UiContext ui) {
		Canvas canvas = ui.canvas();
		boolean over = ui.isOver(this);
		float glow = hover.to(over, Anim.FAST);
		float strength = chosen.to(state.showsHome(), Anim.NORMAL);
		boolean narrow = width < 80;
		if (over) {
			ui.hand();
			if (narrow) {
				ui.tooltip("Startseite");
			}
		}
		if (glow > 0) {
			canvas.rect(x, y, width, height, 9, Colors.fade(ThemeManager.SURFACE_HOVER, glow * (1 - strength)));
		}
		float middle = y + height / 2;
		float iconX = narrow ? x + width / 2 : x + 20;
		int bright = Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.35F);
		if (strength > 0) {
			canvas.shadow(iconX - 6, middle - 6, 12, 12, 6, 9, Colors.fade(ThemeManager.accent(0), 0.5F * strength));
		}
		canvas.icon("house", iconX, middle, 16 + 1.5F * glow * (1 - strength), Colors.mix(Colors.mix(0xFFA6A9BB, bright, glow), bright, strength));
		if (!narrow) {
			canvas.textCentered(strength > 0.5F ? UiFont.SEMIBOLD : UiFont.MEDIUM, 12, "Start", x + 38 + 2 * glow * (1 - strength), middle, Colors.mix(Colors.mix(0xFFA6A9BB, 0xFFE2E3EE, glow), ThemeManager.TEXT, strength));
		}
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		if (!contains(mouseX, mouseY)) {
			return false;
		}
		state.openHome();
		return true;
	}
}
