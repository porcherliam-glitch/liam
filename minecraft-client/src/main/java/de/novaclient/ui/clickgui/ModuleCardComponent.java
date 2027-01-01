package de.novaclient.ui.clickgui;

import java.util.List;

import de.novaclient.NovaClient;
import de.novaclient.fx.SoundFx;
import de.novaclient.module.Module;
import de.novaclient.setting.HeadingSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Component;
import de.novaclient.ui.component.ToggleSwitch;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.input.KeyState;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;

/** One module: name, description, switch, key, settings and favorite star. */
final class ModuleCardComponent extends Component {
	static final float HEIGHT = 94;
	private static final float PADDING = 13;
	private static final float RADIUS = 12;

	private final Module module;
	private final ModuleGridComponent grid;
	private final ToggleSwitch toggle;
	private final Anim left = new Anim(0);
	private final Anim top = new Anim(0);
	private final Anim cardWidth = new Anim(0);
	private final Anim on;
	private final Anim hover = new Anim(0);
	private final Anim chosen = new Anim(0);
	private final Anim star = new Anim(0);
	private List<String> lines = List.of();
	private float linesFor = -1;
	private float age;
	private boolean placed;

	ModuleCardComponent(Module module, ModuleGridComponent grid) {
		this.module = module;
		this.grid = grid;
		this.on = new Anim(module.isEnabled() ? 1 : 0);
		this.toggle = new ToggleSwitch(module::isEnabled, this::toggle);
	}

	Module module() {
		return module;
	}

	void toggle() {
		module.toggle();
		SoundFx.menu(module.isEnabled() ? "on" : "off");
		NovaClient.config().changed();
	}

	/** Lets the card fade in again after the given delay in seconds. */
	void appear(float delay) {
		age = -delay;
		placed = false;
	}

	/** Moves to a new place; the first time without gliding. Positions are relative to the scrolled content. */
	void place(float newLeft, float newTop, float newWidth) {
		if (!placed) {
			left.set(newLeft);
			top.set(newTop);
			cardWidth.set(newWidth);
			placed = true;
		}
		left.glide(newLeft, Anim.NORMAL);
		top.glide(newTop, Anim.NORMAL);
		cardWidth.glide(newWidth, Anim.NORMAL);
	}

	void moveWithContent(float contentX, float contentY) {
		setBounds(contentX + left.get(), contentY + top.get(), cardWidth.get(), HEIGHT);
	}

	@Override
	public void render(UiContext ui) {
		renderCard(ui, false, false);
	}

	void renderCard(UiContext ui, boolean opened, boolean showCategory) {
		Canvas canvas = ui.canvas();
		age += AnimationManager.enabled() ? AnimationManager.delta() : 10;
		float appear = Anim.easeOut(age / 0.24F);
		if (appear <= 0) {
			return;
		}
		boolean over = ui.isOver(this);
		if (over) {
			ui.hand();
		}
		float glow = hover.to(over, Anim.FAST);
		float active = on.to(module.isEnabled(), Anim.SLOW);
		float selected = chosen.to(opened, Anim.NORMAL);
		canvas.save();
		canvas.opacity(appear);
		canvas.translate(0, (1 - appear) * 12 - glow * 1.5F);
		if (glow > 0) {
			canvas.shadow(x + 4, y + 8, width - 8, height - 8, RADIUS, 16, Colors.fade(0x70000000, glow));
		}
		if (selected > 0) {
			canvas.shadow(x + 2, y + 2, width - 4, height - 4, RADIUS, 12, Colors.fade(ThemeManager.primary(), 0.28F * selected));
		}
		canvas.rect(x, y, width, height, RADIUS, Colors.mix(ThemeManager.raised(), ThemeManager.panel(), 0.55F + 0.45F * glow));
		if (active > 0) {
			canvas.gradientDiagonal(x, y, width, height, RADIUS, Colors.fade(ThemeManager.accent(0), 0.22F * active),
					Colors.fade(ThemeManager.accent(0.8F), 0.05F * active));
		}
		canvas.outline(x, y, width, height, RADIUS, canvas.hairline(),
				Colors.fade(Colors.mix(ThemeManager.LINE, ThemeManager.LINE_STRONG, glow), 1 - Math.max(active, selected)));
		if (active > 0) {
			canvas.outlineGradient(x, y, width, height, RADIUS, canvas.hairline(), Colors.fade(ThemeManager.accent(0), 0.7F * active),
					Colors.fade(ThemeManager.accent(0.8F), 0.18F * active));
		}
		if (selected > 0) {
			canvas.outline(x, y, width, height, RADIUS, 1.4F, Colors.fade(Colors.mix(ThemeManager.primary(), 0xFFFFFFFF, 0.2F), selected));
		}

		float textWidth = width - 2 * PADDING - ToggleSwitch.WIDTH - 8;
		canvas.textCentered(UiFont.SEMIBOLD, 12.5F, UiFont.SEMIBOLD.fit(module.name(), 12.5F, textWidth), x + PADDING, y + 21,
				Colors.mix(0xFFD6D7E3, ThemeManager.TEXT, Math.max(active, glow)));
		if (linesFor != cardWidth.get()) {
			linesFor = cardWidth.get();
			lines = UiFont.MEDIUM.wrap(module.description(), 10.5F, width - 2 * PADDING - 4, 2);
		}
		for (int i = 0; i < lines.size(); i++) {
			canvas.textCentered(UiFont.MEDIUM, 10.5F, lines.get(i), x + PADDING, y + 40 + i * 13.5F, ThemeManager.MUTED);
		}
		toggle.place(x + width - PADDING, y + 21);
		toggle.render(ui);
		renderFooter(ui, showCategory);
		canvas.restore();
	}

	private void renderFooter(UiContext ui, boolean showCategory) {
		Canvas canvas = ui.canvas();
		float middle = footerY();
		boolean hasKey = module.key() != Module.NO_KEY;
		float keyWidth = keyWidth();
		boolean overKey = ui.isOver(x + PADDING - 3, middle - 10, keyWidth + 6, 20);
		if (overKey) {
			ui.tooltip(hasKey ? "Taste ändern" : "Taste festlegen");
		}
		int keyColor = overKey ? ThemeManager.TEXT : hasKey ? 0xFFC3C5D4 : ThemeManager.FAINT;
		if (hasKey || overKey) {
			canvas.rect(x + PADDING, middle - 8.5F, keyWidth, 17, 5.5F, overKey ? ThemeManager.SURFACE_HOVER : ThemeManager.SURFACE);
			canvas.outline(x + PADDING, middle - 8.5F, keyWidth, 17, 5.5F, canvas.hairline(), ThemeManager.LINE);
		}
		canvas.icon(Icon.KEYBOARD, x + PADDING + (hasKey ? 12 : keyWidth / 2), middle, 12, keyColor);
		if (hasKey) {
			canvas.textCentered(UiFont.SEMIBOLD, 9.5F, KeyState.name(module.key()), x + PADDING + 21, middle, keyColor);
		}
		if (showCategory) {
			canvas.textCentered(UiFont.MEDIUM, 9.5F, module.category().title(), x + PADDING + keyWidth + 8, middle, ThemeManager.FAINT);
		}

		boolean overStar = ui.isOver(x + width - PADDING - 17, middle - 10, 22, 20);
		if (overStar) {
			ui.tooltip(module.isFavorite() ? "Aus Favoriten entfernen" : "Zu Favoriten");
		}
		float strength = star.to(module.isFavorite(), Anim.FAST);
		canvas.icon(module.isFavorite() ? Icon.STAR_FILLED : Icon.STAR, x + width - PADDING - 6, middle, 13 + 2 * strength * (1 - strength) * 4,
				Colors.mix(overStar ? ThemeManager.TEXT : ThemeManager.FAINT, ThemeManager.WARNING, strength));
		int settings = (int) module.settings().stream().filter(setting -> !(setting instanceof HeadingSetting)).count();
		if (settings > 0) {
			boolean overSettings = ui.isOver(x + width - PADDING - 47, middle - 10, 30, 20);
			if (overSettings) {
				ui.tooltip(settings == 1 ? "1 Einstellung" : settings + " Einstellungen");
			}
			int color = overSettings ? ThemeManager.TEXT : ThemeManager.FAINT;
			String number = String.valueOf(settings);
			float numberWidth = UiFont.MEDIUM.width(number, 9.5F);
			canvas.textCentered(UiFont.MEDIUM, 9.5F, number, x + width - PADDING - 22 - numberWidth, middle, color);
			canvas.icon(Icon.SETTINGS, x + width - PADDING - 31 - numberWidth, middle, 13, color);
		}
	}

	private float footerY() {
		return y + height - 17;
	}

	private float keyWidth() {
		return module.key() == Module.NO_KEY ? 22 : UiFont.SEMIBOLD.width(KeyState.name(module.key()), 9.5F) + 28;
	}

	/** Middle of the star (used by the in-game test). */
	float[] starCenter() {
		return new float[] {x + width - PADDING - 6, footerY()};
	}

	float[] keyCenter() {
		return new float[] {x + PADDING + keyWidth() / 2, footerY()};
	}

	ToggleSwitch toggleSwitch() {
		return toggle;
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		if (!contains(mouseX, mouseY)) {
			return false;
		}
		// The whole upper right corner switches, so nobody has to aim.
		if (button == 0 && mouseX > x + width - PADDING - ToggleSwitch.WIDTH - 8 && mouseY < y + 38) {
			toggle();
			return true;
		}
		if (button == 2) {
			toggle();
			return true;
		}
		if (mouseY > footerY() - 11) {
			if (mouseX > x + width - PADDING - 17) {
				module.setFavorite(!module.isFavorite());
				NovaClient.config().changed();
				return true;
			}
			if (mouseX < x + PADDING + keyWidth() + 3) {
				grid.openWithKey(module);
				return true;
			}
		}
		grid.open(module);
		return true;
	}
}
