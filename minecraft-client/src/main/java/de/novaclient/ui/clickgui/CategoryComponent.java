package de.novaclient.ui.clickgui;

import de.novaclient.Modules;
import de.novaclient.config.ClientSettings;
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
		return state.searching() ? state.searchCategory() == category : state.category() == category && !state.showsHome();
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
		int color = Colors.mix(Colors.mix(0xFFA6A9BB, 0xFFE2E3EE, glow), ThemeManager.TEXT, strength);
		canvas.save();
		if (dimmed) {
			canvas.opacity(0.4F);
		}
		float middle = y + height / 2;
		int own = ClientSettings.INSTANCE.colorful() ? category.color() : Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.25F);
		float iconX = narrow ? x + width / 2 : x + 20;
		if (strength > 0) {
			canvas.shadow(iconX - 6, middle - 6, 12, 12, 6, 9, Colors.fade(own, 0.5F * strength));
		}
		canvas.icon(category.icon(), iconX, middle, 16 + 1.5F * glow * (1 - strength), Colors.mix(Colors.mix(ThemeManager.MUTED, own, 0.55F + 0.45F * glow), own, strength));
		if (!narrow) {
			canvas.textCentered(strength > 0.5F ? UiFont.SEMIBOLD : UiFont.MEDIUM, 12, category.title(), x + 38 + 2 * glow * (1 - strength), middle, color);
		}
		if (!narrow && !(state.searching() && category == Category.SETTINGS)) {
			long on = state.searching() ? 0 : Modules.all().stream().filter(module -> module.category() == category && module.isEnabled()).count();
			if (on > 0) {
				canvas.shadow(x + width - 43, middle - 2, 4, 4, 2, 4, Colors.fade(ThemeManager.SUCCESS, 0.8F));
				canvas.circle(x + width - 41, middle, 1.8F, ThemeManager.SUCCESS);
			}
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
