package de.novaclient.ui.component;

import de.novaclient.fx.SoundFx;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;

/** A button with icon and text, or only one of them. */
public final class Button extends Component implements KeyTarget {
	public enum Style { PRIMARY, NORMAL, DANGER, GHOST }

	private static final float SIZE = 11;

	private final Icon icon;
	private final String label;
	private final Style style;
	private final Runnable action;
	private final Anim hover = new Anim(0);
	private String tooltip;
	private boolean active;
	private boolean disabled;

	public Button(Icon icon, String label, Style style, Runnable action) {
		this.icon = icon;
		this.label = label;
		this.style = style;
		this.action = action;
	}

	/** A square button without text. */
	public static Button icon(Icon icon, String tooltip, Runnable action) {
		Button button = new Button(icon, null, Style.GHOST, action);
		button.tooltip = tooltip;
		return button;
	}

	/** Shown as switched on. */
	public Button active(boolean on) {
		active = on;
		return this;
	}

	public Button disabled(boolean off) {
		disabled = off;
		return this;
	}

	public float preferredWidth() {
		float text = label == null ? 0 : UiFont.SEMIBOLD.width(label, SIZE);
		return 22 + text + (icon == null ? 0 : label == null ? 6 : 19);
	}

	/** Places the button by its right edge and returns its left edge. */
	public float placeRight(float right, float top, float buttonHeight) {
		float buttonWidth = label == null ? buttonHeight : preferredWidth();
		setBounds(right - buttonWidth, top, buttonWidth, buttonHeight);
		return x;
	}

	@Override
	public void render(UiContext ui) {
		Canvas canvas = ui.canvas();
		boolean over = !disabled && ui.isOver(this);
		float glow = hover.to(over, Anim.FAST);
		if (over) {
			ui.hand();
			if (tooltip != null) {
				ui.tooltip(tooltip);
			}
		}
		canvas.save();
		if (disabled) {
			canvas.opacity(0.4F);
		}
		float radius = Math.min(9, height / 3);
		int content = ThemeManager.TEXT;
		switch (style) {
			case PRIMARY -> {
				canvas.shadow(x + 3, y + 5, width - 6, height - 6, radius, 11, Colors.fade(ThemeManager.primary(), 0.25F + 0.25F * glow));
				canvas.gradientX(x, y, width, height, radius, ThemeManager.accent(0), ThemeManager.accent(0.6F));
				canvas.rect(x, y, width, height, radius, Colors.fade(0xFFFFFFFF, 0.1F * glow));
				content = ThemeManager.onAccent();
			}
			case NORMAL -> {
				canvas.rect(x, y, width, height, radius, Colors.mix(ThemeManager.SURFACE, ThemeManager.SURFACE_HOVER, glow));
				canvas.outline(x, y, width, height, radius, canvas.hairline(), Colors.mix(ThemeManager.LINE, ThemeManager.LINE_STRONG, glow));
			}
			case DANGER -> {
				canvas.rect(x, y, width, height, radius, Colors.fade(ThemeManager.ERROR, 0.12F + 0.1F * glow));
				canvas.outline(x, y, width, height, radius, canvas.hairline(), Colors.fade(ThemeManager.ERROR, 0.35F + 0.3F * glow));
				content = ThemeManager.ERROR;
			}
			case GHOST -> {
				if (active) {
					canvas.rect(x, y, width, height, radius, Colors.fade(ThemeManager.primary(), 0.18F + 0.08F * glow));
				} else if (glow > 0) {
					canvas.rect(x, y, width, height, radius, Colors.fade(ThemeManager.SURFACE_HOVER, glow));
				}
				content = active ? Colors.mix(ThemeManager.primary(), 0xFFFFFFFF, 0.3F) : Colors.mix(ThemeManager.MUTED, ThemeManager.TEXT, glow);
			}
		}
		float centerY = y + height / 2;
		if (label == null) {
			canvas.icon(icon, x + width / 2, centerY, Math.min(16, height * 0.58F), content);
		} else {
			float text = UiFont.SEMIBOLD.width(label, SIZE);
			float start = x + (width - text - (icon == null ? 0 : 19)) / 2;
			if (icon != null) {
				canvas.icon(icon, start + 6.5F, centerY, 13, content);
				start += 19;
			}
			canvas.textCentered(UiFont.SEMIBOLD, SIZE, label, start, centerY, content);
		}
		canvas.restore();
	}

	@Override
	public Component area() {
		return this;
	}

	@Override
	public void activate(UiContext ui) {
		if (!disabled) {
			action.run();
		}
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		if (disabled || !contains(mouseX, mouseY)) {
			return false;
		}
		SoundFx.menu("click");
		action.run();
		return true;
	}
}
