package de.novaclient.ui.clickgui;

import de.novaclient.NovaClient;
import de.novaclient.config.ClientSettings;
import de.novaclient.ui.component.Button;
import de.novaclient.ui.component.Component;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.theme.ThemeManager;

/** Upper edge of the window: search, buttons and the area to drag the window. */
final class HeaderComponent extends Component {
	static final float HEIGHT = 56;

	private final ClickGuiScreen screen;
	private final MenuState state;
	private final SearchComponent search;
	private final Button settings;
	private final Button layout;
	private final Button close;
	private double grabX;
	private double grabY;

	HeaderComponent(ClickGuiScreen screen, MenuState state) {
		this.screen = screen;
		this.state = state;
		this.search = new SearchComponent("Module suchen", state::setQuery).shortcut("Strg F");
		this.settings = Button.icon(Icon.PALETTE, "Aussehen ändern", screen::openSettingsPage);
		this.layout = Button.icon("layout-grid", "Karten oder Liste", () -> {
			ClientSettings.INSTANCE.switchLayout();
			NovaClient.config().changed();
		});
		this.close = Button.icon(Icon.CLOSE, "Schließen (Esc)", screen::onClose);
	}

	SearchComponent search() {
		return search;
	}

	@Override
	public void render(UiContext ui) {
		float buttonTop = y + (height - 30) / 2;
		float left = close.placeRight(x + width - 14, buttonTop, 30);
		left = settings.placeRight(left - 4, buttonTop, 30);
		left = layout.picture(ClientSettings.INSTANCE.asList() ? "layout-list" : "layout-grid").placeRight(left - 4, buttonTop, 30);
		search.setBounds(x + 18, y + (height - 32) / 2, Math.min(300, left - x - 30), 32);
		if (!search.text().equals(state.query())) {
			search.setText(state.query());
		}
		search.render(ui);
		settings.render(ui);
		layout.render(ui);
		close.render(ui);
		ui.canvas().rect(x, y + height - 0.6F, width, 0.6F, 0, ThemeManager.LINE);
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		if (search.mousePressed(ui, mouseX, mouseY, button) || settings.mousePressed(ui, mouseX, mouseY, button) || layout.mousePressed(ui, mouseX, mouseY, button)
				|| close.mousePressed(ui, mouseX, mouseY, button)) {
			return true;
		}
		if (!contains(mouseX, mouseY)) {
			return false;
		}
		grabX = mouseX;
		grabY = mouseY;
		ui.capture(this);
		return true;
	}

	@Override
	public void mouseDragged(UiContext ui, double mouseX, double mouseY) {
		screen.moveWindow((float) (mouseX - grabX), (float) (mouseY - grabY));
		grabX = mouseX;
		grabY = mouseY;
	}
}
