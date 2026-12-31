package de.novaclient.ui.clickgui;

import java.util.function.Consumer;

import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.component.TextField;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.input.KeyEvent;

/** The search field with magnifier and clear button. */
public final class SearchComponent extends TextField {
	private final Consumer<String> listener;
	private final Anim clear = new Anim(0);
	private String shortcut;

	public SearchComponent(String hint, Consumer<String> listener) {
		super(11.5F, 32);
		this.listener = listener;
		placeholder(hint);
		onChange(listener);
	}

	/** Shows the keys that lead here at the right end of the empty field. */
	public SearchComponent shortcut(String keys) {
		shortcut = keys;
		return this;
	}

	public void clear() {
		setText("");
		listener.accept("");
	}

	/** Escape clears the search and leaves the field. */
	@Override
	public boolean receiveKey(KeyEvent event) {
		if (event.isEscape() && !text().isEmpty()) {
			clear();
		}
		return super.receiveKey(event);
	}

	@Override
	protected float paddingLeft() {
		return 32;
	}

	@Override
	protected float paddingRight() {
		return 28;
	}

	@Override
	protected void renderFrame(Canvas canvas, float focused, boolean hovered) {
		float radius = Math.min(10, height / 3);
		if (focused > 0) {
			canvas.shadow(x + 2, y + 2, width - 4, height - 4, radius, 10, Colors.fade(ThemeManager.primary(), 0.22F * focused));
		}
		canvas.rect(x, y, width, height, radius, ThemeManager.raised());
		canvas.rect(x, y, width, height, radius, hovered ? ThemeManager.SURFACE_HOVER : ThemeManager.SURFACE);
		canvas.outline(x, y, width, height, radius, canvas.hairline(), Colors.mix(ThemeManager.LINE, ThemeManager.primary(), focused));
		canvas.icon(Icon.SEARCH, x + 17, y + height / 2, 14, Colors.mix(ThemeManager.MUTED, ThemeManager.primary(), focused));
	}

	@Override
	public void render(UiContext ui) {
		super.render(ui);
		float visible = clear.to(!text().isEmpty(), Anim.FAST);
		if (shortcut != null && visible < 1 && width > 200) {
			float badge = UiFont.MEDIUM.width(shortcut, 9) + 12;
			ui.canvas().rect(x + width - badge - 8, y + height / 2 - 8, badge, 16, 5, Colors.fade(ThemeManager.SURFACE_HOVER, 1 - visible));
			ui.canvas().textMiddle(UiFont.MEDIUM, 9, shortcut, x + width - 8 - badge / 2, y + height / 2, Colors.fade(ThemeManager.FAINT, 1 - visible));
		}
		if (visible > 0) {
			boolean over = ui.isOver(x + width - 26, y, 26, height);
			if (over) {
				ui.hand();
				ui.tooltip("Suche leeren");
			}
			ui.canvas().circle(x + width - 15, y + height / 2, 8, Colors.fade(ThemeManager.SURFACE_HOVER, visible));
			ui.canvas().icon(Icon.CLOSE, x + width - 15, y + height / 2, 10, Colors.fade(over ? ThemeManager.TEXT : ThemeManager.MUTED, visible));
		}
	}

	/** Middle of the clear button (used by the in-game test). */
	public float[] clearCenter() {
		return new float[] {x + width - 15, y + height / 2};
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		if (contains(mouseX, mouseY) && mouseX > x + width - 26 && !text().isEmpty()) {
			clear();
			focus(ui, false);
			return true;
		}
		return super.mousePressed(ui, mouseX, mouseY, button);
	}
}
