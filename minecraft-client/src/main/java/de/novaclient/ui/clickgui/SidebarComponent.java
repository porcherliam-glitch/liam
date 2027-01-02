package de.novaclient.ui.clickgui;

import java.util.Arrays;
import java.util.List;

import de.novaclient.NovaClient;
import de.novaclient.module.Category;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.component.Button;
import de.novaclient.ui.component.Component;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;

/** Left side of the window: logo, categories and the button for the HUD editor. */
final class SidebarComponent extends Component {
	private final List<CategoryComponent> categories;
	private final Button hudEditor;
	private final Button hudEditorSmall;
	private final HomeEntry home;
	private final UserCard user;
	private final Anim markerY = new Anim(-1);
	private final Anim marker = new Anim(0);

	SidebarComponent(ClickGuiScreen screen, MenuState state) {
		categories = Arrays.stream(Category.values()).map(category -> new CategoryComponent(category, state)).toList();
		hudEditor = new Button(Icon.EDIT, "HUD-Editor", Button.Style.NORMAL, screen::openHudEditor);
		hudEditorSmall = Button.icon(Icon.EDIT, "HUD-Editor", screen::openHudEditor);
		home = new HomeEntry(state);
		user = new UserCard(state::openHome);
	}

	CategoryComponent category(Category category) {
		return categories.get(category.ordinal());
	}

	Button hudEditorButton() {
		return narrow() ? hudEditorSmall : hudEditor;
	}

	private boolean narrow() {
		return width < 100;
	}

	@Override
	public void render(UiContext ui) {
		Canvas canvas = ui.canvas();
		canvas.corners(Canvas.TOP_LEFT | Canvas.BOTTOM_LEFT);
		canvas.rect(x, y, width, height, ThemeManager.radius(), Colors.fade(ThemeManager.raised(), 0.72F));
		canvas.corners(Canvas.ALL);
		canvas.rect(x + width - 0.6F, y, 0.6F, height, 0, ThemeManager.LINE);
		renderLogo(canvas);

		float top = y + HeaderComponent.HEIGHT + 8;
		float bottom = y + height - 52 - UserCard.HEIGHT;
		float step = Math.min(38, (bottom - top) / (categories.size() + 1));
		float entry = Math.min(34, step - 2);
		home.setBounds(x + 10, top, width - 20, entry);
		top += step;
		Component chosen = home.chosen() ? home : null;
		for (int i = 0; i < categories.size(); i++) {
			// A little gap in front of the settings.
			float extra = i == categories.size() - 1 ? Math.max(0, Math.min(8, bottom - top - step * categories.size())) : 0;
			CategoryComponent component = categories.get(i);
			component.setBounds(x + 10, top + i * step + extra, width - 20, entry);
			if (component.isChosen()) {
				chosen = component;
			}
		}
		float strength = marker.to(chosen != null, Anim.NORMAL);
		if (chosen != null) {
			float target = chosen.y() - y;
			if (markerY.get() < 0 || strength < 0.05F) {
				markerY.set(target);
			}
			markerY.glide(target, Anim.NORMAL);
		}
		if (strength > 0) {
			float markerTop = y + markerY.get();
			canvas.gradientX(x + 10, markerTop, width - 20, entry, 9, Colors.fade(ThemeManager.accent(0), 0.26F * strength),
					Colors.fade(ThemeManager.accent(0.7F), 0.07F * strength));
			canvas.outlineGradient(x + 10, markerTop, width - 20, entry, 9, canvas.hairline(),
					Colors.fade(ThemeManager.accent(0), 0.5F * strength), Colors.fade(ThemeManager.accent(0.7F), 0.1F * strength));
			canvas.shadow(x + 9, markerTop + 8, 3, entry - 16, 1.5F, 6, Colors.fade(ThemeManager.accent(0), 0.8F * strength));
			canvas.gradientY(x + 9, markerTop + 8, 3, entry - 16, 1.5F, Colors.fade(ThemeManager.accent(0), strength),
					Colors.fade(ThemeManager.accent(0.7F), strength));
		}
		home.render(ui);
		categories.forEach(component -> component.render(ui));
		user.setBounds(x + 10, y + height - 48 - UserCard.HEIGHT, width - 20, UserCard.HEIGHT);
		user.render(ui);

		Button button = hudEditorButton();
		button.setBounds(x + 10, y + height - 42, width - 20, 30);
		button.render(ui);
	}

	private void renderLogo(Canvas canvas) {
		float middle = y + HeaderComponent.HEIGHT / 2;
		float logoX = narrow() ? x + width / 2 : x + 28;
		canvas.shadow(logoX - 9, middle - 9, 18, 18, 9, 16, Colors.fade(ThemeManager.accent(0), 0.4F));
		canvas.iconGradient(Icon.LOGO, logoX, middle, 26, Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.25F), ThemeManager.accent(1));
		if (narrow()) {
			return;
		}
		canvas.textGradient(UiFont.SEMIBOLD, 16, "NOVA", x + 47, middle + 1.5F, 1.6F, 0xFFFFFFFF, Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.45F));
		canvas.text(UiFont.MEDIUM, 9, "Client " + NovaClient.version(), x + 47.5F, middle + 13.5F, ThemeManager.MUTED);
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		if (home.mousePressed(ui, mouseX, mouseY, button) || user.mousePressed(ui, mouseX, mouseY, button)) {
			return true;
		}
		for (CategoryComponent category : categories) {
			if (category.mousePressed(ui, mouseX, mouseY, button)) {
				return true;
			}
		}
		return hudEditorButton().mousePressed(ui, mouseX, mouseY, button);
	}
}
