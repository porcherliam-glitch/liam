package de.novaclient.ui.clickgui;

import de.novaclient.module.Category;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.component.Component;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;

/** One category in the sidebar: icon, name and number of modules. */
final class CategoryComponent extends Component {
	private final Category category;
	private final MenuState state;
	private final Anim hover = new Anim(0);
	private final Anim chosen = new Anim(0);

	CategoryComponent(Category category, MenuState state) {
		this.category = category;
		this.state = state;
	}

	Category category() {
		return category;
	}

	boolean isChosen() {
		return state.searching() ? state.searchCategory() == category : state.category() == category;
	}

	@Override
	public void render(UiContext ui) {
		Canvas canvas = ui.canvas();
		boolean over = ui.isOver(this);
		float glow = hover.to(over, Anim.FAST);
		float strength = chosen.to(isChosen(), Anim.NORMAL);
		boolean narrow = width < 80;
		if (over) {
			ui.hand();
			if (narrow) {
				ui.tooltip(category.title());
			}
		}
		if (glow > 0) {
			canvas.rect(x, y, width, height, 9, Colors.fade(ThemeManager.SURFACE_HOVER, glow * (1 - strength)));
		}
		int count = state.count(category);
		boolean dimmed = state.searching() && count == 0;
		int color = Colors.mix(Colors.mix(ThemeManager.MUTED, 0xFFCDCEDC, glow), ThemeManager.TEXT, strength);
		canvas.save();
		if (dimmed) {
			canvas.opacity(0.4F);
		}
		float middle = y + height / 2;
		int iconColor = Colors.mix(color, Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.25F), strength);
		canvas.icon(category.icon(), narrow ? x + width / 2 : x + 20, middle, 16, iconColor);
		if (!narrow) {
			canvas.textCentered(strength > 0.5F ? UiFont.SEMIBOLD : UiFont.MEDIUM, 12, category.title(), x + 38, middle, color);
		}
		if (!narrow && !(state.searching() && category == Category.SETTINGS)) {
			String number = String.valueOf(count);
			float badge = Math.max(20, UiFont.SEMIBOLD.width(number, 9.5F) + 11);
			canvas.rect(x + width - badge - 8, middle - 8, badge, 16, 8,
					Colors.mix(ThemeManager.SURFACE, Colors.fade(ThemeManager.primary(), 0.25F), strength));
			canvas.textMiddle(UiFont.SEMIBOLD, 9.5F, number, x + width - 8 - badge / 2, middle,
					Colors.mix(ThemeManager.FAINT, ThemeManager.TEXT, Math.max(strength, state.searching() && count > 0 ? 0.8F : 0)));
		}
		canvas.restore();
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		if (!contains(mouseX, mouseY)) {
			return false;
		}
		state.select(category);
		return true;
	}
}
