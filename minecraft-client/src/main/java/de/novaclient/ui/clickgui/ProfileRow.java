package de.novaclient.ui.clickgui;

import java.util.List;
import java.util.Locale;

import de.novaclient.NovaClient;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.component.Button;
import de.novaclient.ui.component.Component;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;

/** One saved profile with its buttons. */
final class ProfileRow extends Component {
	static final float HEIGHT = 44;

	private final String name;
	private final Button load;
	private final Button rename;
	private final Button copy;
	private final Button export;
	private final Button delete;
	private final Anim hover = new Anim(0);
	private final Anim active = new Anim(0);

	ProfileRow(String name, ProfileActions actions) {
		this.name = name;
		this.load = new Button(null, "Laden", Button.Style.NORMAL, () -> actions.load(name));
		this.rename = Button.icon(Icon.EDIT, "Umbenennen", () -> actions.rename(name));
		this.copy = Button.icon(Icon.COPY, "In die Zwischenablage kopieren", () -> actions.copy(name));
		this.export = Button.icon(Icon.EXPORT, "Als Datei exportieren", () -> actions.export(name));
		this.delete = Button.icon(Icon.TRASH, "Löschen", () -> actions.delete(name));
	}

	String name() {
		return name;
	}

	/** Load, rename, copy, export, delete. */
	List<Button> buttons() {
		return List.of(load, rename, copy, export, delete);
	}

	@Override
	public void render(UiContext ui) {
		Canvas canvas = ui.canvas();
		boolean isActive = name.equals(NovaClient.config().activeProfile());
		float glow = hover.to(ui.isOver(this), Anim.FAST);
		float strength = active.to(isActive, Anim.NORMAL);
		canvas.rect(x, y, width, height, 11, Colors.mix(ThemeManager.SURFACE, ThemeManager.SURFACE_HOVER, glow * 0.7F));
		canvas.rect(x, y, width, height, 11, Colors.fade(ThemeManager.primary(), 0.13F * strength));
		canvas.outline(x, y, width, height, 11, canvas.hairline(), Colors.mix(ThemeManager.LINE, Colors.fade(ThemeManager.primary(), 0.55F), strength));
		float middle = y + height / 2;
		// The first letter in colors that belong to the name
		float hue = Math.floorMod(name.hashCode(), 360) / 360F;
		canvas.gradientDiagonal(x + 8, middle - 13, 26, 26, 9, Colors.fromHsv(hue, 0.62F, 0.95F, 1), Colors.fromHsv((hue + 0.12F) % 1, 0.72F, 0.72F, 1));
		canvas.outline(x + 8, middle - 13, 26, 26, 9, canvas.hairline(), 0x50FFFFFF);
		canvas.textMiddle(UiFont.SEMIBOLD, 12, name.substring(0, 1).toUpperCase(Locale.ROOT), x + 21, middle, 0xFFFFFFFF);

		float right = x + width - 8;
		for (Button button : List.of(delete, export, copy, rename)) {
			right = button.placeRight(right, middle - 13, 26) - 2;
			button.render(ui);
		}
		right = load.placeRight(right - 6, middle - 13, 26);
		load.render(ui);

		float space = right - x - 42 - 12 - (isActive ? 48 : 0);
		String text = UiFont.SEMIBOLD.fit(name, 12, space);
		float end = x + 42 + canvas.textCentered(UiFont.SEMIBOLD, 12, text, x + 42, middle, ThemeManager.TEXT);
		if (isActive) {
			canvas.rect(end + 9, middle - 8, 36, 16, 8, Colors.fade(ThemeManager.SUCCESS, 0.15F));
			canvas.textMiddle(UiFont.SEMIBOLD, 9.5F, "Aktiv", end + 27, middle, ThemeManager.SUCCESS);
		}
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		for (Button candidate : buttons()) {
			if (candidate.mousePressed(ui, mouseX, mouseY, button)) {
				return true;
			}
		}
		return false;
	}
}
