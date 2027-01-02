package de.novaclient.ui.clickgui;

import java.util.List;

import de.novaclient.NovaClient;
import de.novaclient.config.ClientSettings;
import de.novaclient.fx.SoundFx;
import de.novaclient.module.Module;
import de.novaclient.setting.HeadingSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.component.Component;
import de.novaclient.ui.component.Glow;
import de.novaclient.ui.component.ToggleSwitch;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.input.KeyState;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.ModuleIcons;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;

/** One module: its icon, name, description, switch, key, number of settings and favorite star. */
final class ModuleCardComponent extends Component {
	private static final float PADDING = 12;
	private static final float RADIUS = 13;
	private static final float TILE = 34;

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
	private final int settings;
	private List<String> lines = List.of();
	private float linesFor = -1;
	private float age;
	private boolean placed;
	private boolean list;

	ModuleCardComponent(Module module, ModuleGridComponent grid) {
		this.module = module;
		this.grid = grid;
		this.on = new Anim(module.isEnabled() ? 1 : 0);
		this.toggle = new ToggleSwitch(module::isEnabled, this::toggle);
		this.settings = (int) module.settings().stream().filter(setting -> !(setting instanceof HeadingSetting)).count();
	}

	static float height(boolean list) {
		return list ? 44 : 88;
	}

	Module module() {
		return module;
	}

	void toggle() {
		module.toggle();
		RecentModules.used(module);
		SoundFx.menu(module.isEnabled() ? "on" : "off");
		NovaClient.config().changed();
	}

	/** Lets the card fade in again after the given delay in seconds. */
	void appear(float delay) {
		age = -delay;
		placed = false;
	}

	/** Moves to a new place; the first time without gliding. Positions are relative to the scrolled content. */
	void place(float newLeft, float newTop, float newWidth, boolean asList) {
		if (!placed || asList != list) {
			left.set(newLeft);
			top.set(newTop);
			cardWidth.set(newWidth);
			placed = true;
			list = asList;
		}
		left.glide(newLeft, Anim.NORMAL);
		top.glide(newTop, Anim.NORMAL);
		cardWidth.glide(newWidth, Anim.NORMAL);
	}

	void moveWithContent(float contentX, float contentY) {
		setBounds(contentX + left.get(), contentY + top.get(), cardWidth.get(), height(list));
	}

	@Override
	public void render(UiContext ui) {
		renderCard(ui, false, false);
	}

	void renderCard(UiContext ui, boolean opened, boolean showCategory) {
		Canvas canvas = ui.canvas();
		age += AnimationManager.enabled() ? AnimationManager.delta() : 10;
		float appear = Anim.easeOut(age / 0.28F);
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
		canvas.scale(0.96F + 0.04F * appear, x + width / 2, y + height / 2);
		canvas.translate(0, (1 - appear) * 14 - glow * 1.5F);
		renderPlate(ui, glow, active, selected);
		renderTile(canvas, active, glow);
		float textX = x + PADDING + TILE + 11;
		float textWidth = width - (textX - x) - PADDING - ToggleSwitch.WIDTH - 8;
		if (list) {
			float name = canvas.textCentered(UiFont.SEMIBOLD, 12.5F, UiFont.SEMIBOLD.fit(module.name(), 12.5F, 150), textX - 2, y + height / 2, Colors.mix(0xFFD6D7E3, ThemeManager.TEXT, Math.max(active, glow)));
			float right = renderMeta(ui, showCategory, x + width - PADDING - ToggleSwitch.WIDTH - 14, y + height / 2, true);
			float start = Math.max(textX + 138, textX + name + 12);
			canvas.textCentered(UiFont.MEDIUM, 10.5F, UiFont.MEDIUM.fit(module.description(), 10.5F, right - start - 14), start, y + height / 2, ThemeManager.MUTED);
			toggle.place(x + width - PADDING, y + height / 2);
		} else {
			canvas.textCentered(UiFont.SEMIBOLD, 12.5F, UiFont.SEMIBOLD.fit(module.name(), 12.5F, textWidth), textX, y + 21, Colors.mix(0xFFD6D7E3, ThemeManager.TEXT, Math.max(active, glow)));
			renderMeta(ui, showCategory, textX, y + 37.5F, false);
			if (linesFor != cardWidth.get()) {
				linesFor = cardWidth.get();
				lines = UiFont.MEDIUM.wrap(module.description(), 10.5F, width - 2 * PADDING - 2, 2);
			}
			for (int i = 0; i < lines.size(); i++) {
				canvas.textCentered(UiFont.MEDIUM, 10.5F, lines.get(i), x + PADDING + 1, y + 60 + i * 13.5F, ThemeManager.MUTED);
			}
			toggle.place(x + width - PADDING, y + 22);
		}
		toggle.render(ui);
		canvas.restore();
	}

	private void renderPlate(UiContext ui, float glow, float active, float selected) {
		Canvas canvas = ui.canvas();
		if (glow > 0) {
			canvas.shadow(x + 4, y + 8, width - 8, height - 8, RADIUS, 18, Colors.fade(0x80000000, glow));
		}
		if (selected > 0 || active > 0) {
			canvas.shadow(x + 3, y + 3, width - 6, height - 6, RADIUS, 13, Colors.fade(ThemeManager.primary(), 0.26F * selected + 0.10F * active));
		}
		canvas.rect(x, y, width, height, RADIUS, Colors.fade(Colors.mix(ThemeManager.raised(), ThemeManager.panel(), 0.55F + 0.45F * glow), 0.92F));
		if (active > 0) {
			canvas.gradientDiagonal(x, y, width, height, RADIUS, Colors.fade(ThemeManager.accent(0), 0.20F * active), Colors.fade(ThemeManager.accent(0.8F), 0.05F * active));
		}
		canvas.outline(x, y, width, height, RADIUS, canvas.hairline(), Colors.fade(Colors.mix(ThemeManager.LINE, ThemeManager.LINE_STRONG, glow), 1 - Math.max(active, selected)));
		if (active > 0) {
			canvas.outlineGradient(x, y, width, height, RADIUS, canvas.hairline(), Colors.fade(ThemeManager.accent(0), 0.6F * active), Colors.fade(ThemeManager.accent(0.8F), 0.16F * active));
			if (AnimationManager.enabled()) {
				// A light that runs around the edge
				float[] at = Glow.onEdge(x, y, width, height, AnimationManager.time() * 0.09F + module.id().hashCode() % 97 / 97F);
				canvas.spot(x, y, width, height, RADIUS, 1.3F, at[0], at[1], 58, Colors.fade(Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.55F), active));
			}
		}
		if (selected > 0) {
			canvas.outline(x, y, width, height, RADIUS, 1.4F, Colors.fade(Colors.mix(ThemeManager.primary(), 0xFFFFFFFF, 0.2F), selected));
		}
		Glow.mouse(ui, x, y, width, height, RADIUS);
	}

	private void renderTile(Canvas canvas, float active, float glow) {
		float size = list ? 28 : TILE;
		float tileX = x + PADDING - (list ? 2 : 0);
		float tileY = list ? y + (height - size) / 2 : y + 11;
		int own = ClientSettings.INSTANCE.colorful() ? module.category().color() : Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.3F);
		canvas.rect(tileX, tileY, size, size, 10, Colors.fade(own, (0.11F + 0.06F * glow) * (1 - active)));
		canvas.outline(tileX, tileY, size, size, 10, canvas.hairline(), Colors.fade(own, (0.20F + 0.20F * glow) * (1 - active)));
		if (active > 0) {
			canvas.shadow(tileX + 3, tileY + 4, size - 6, size - 6, 9, 11, Colors.fade(ThemeManager.accent(0), 0.6F * active));
			canvas.gradientDiagonal(tileX, tileY, size, size, 10, Colors.fade(Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.1F), active), Colors.fade(ThemeManager.accent(1), active));
			canvas.gradientY(tileX, tileY, size, size / 2, 10, Colors.fade(0xFFFFFFFF, 0.16F * active), 0x00FFFFFF);
		}
		float pop = 1 + 0.12F * glow + 0.5F * active * (1 - active);
		canvas.icon(ModuleIcons.of(module), tileX + size / 2, tileY + size / 2, (list ? 15 : 18) * pop, Colors.mix(own, ThemeManager.onAccent(), active));
	}

	/** Key, number of settings, star. Returns the left edge when it starts from the right. */
	private float renderMeta(UiContext ui, boolean showCategory, float from, float middle, boolean fromRight) {
		Canvas canvas = ui.canvas();
		boolean hasKey = module.key() != Module.NO_KEY;
		float keyWidth = keyWidth();
		float count = settings == 0 ? 0 : 15 + UiFont.MEDIUM.width(String.valueOf(settings), 9.5F) + 8;
		float total = 18 + count + keyWidth;
		float start = fromRight ? from - total : from;
		keyX = start;
		metaY = middle;
		boolean overKey = ui.isOver(start - 3, middle - 9, keyWidth + 4, 18);
		if (overKey) {
			ui.tooltip(hasKey ? "Taste ändern" : "Taste festlegen");
		}
		int keyColor = overKey ? ThemeManager.TEXT : hasKey ? 0xFFC3C5D4 : ThemeManager.FAINT;
		if (hasKey || overKey) {
			canvas.rect(start - 1, middle - 7.5F, keyWidth - 4, 15, 5, overKey ? ThemeManager.SURFACE_HOVER : ThemeManager.SURFACE);
			canvas.outline(start - 1, middle - 7.5F, keyWidth - 4, 15, 5, canvas.hairline(), ThemeManager.LINE_STRONG);
		}
		canvas.icon(Icon.KEYBOARD, start + 8, middle, 11, keyColor);
		if (hasKey) {
			canvas.textCentered(UiFont.SEMIBOLD, 9, KeyState.name(module.key()), start + 16, middle, keyColor);
		}
		float at = start + keyWidth;
		if (settings > 0) {
			boolean overSettings = ui.isOver(at - 2, middle - 9, count, 18);
			if (overSettings) {
				ui.tooltip(settings == 1 ? "1 Einstellung" : settings + " Einstellungen");
			}
			int color = overSettings ? ThemeManager.TEXT : ThemeManager.FAINT;
			canvas.icon(Icon.SETTINGS, at + 6, middle, 11.5F, color);
			canvas.textCentered(UiFont.MEDIUM, 9.5F, String.valueOf(settings), at + 14, middle, color);
			at += count;
		}
		starX = at + 6;
		boolean overStar = ui.isOver(starX - 8, middle - 9, 16, 18);
		if (overStar) {
			ui.tooltip(module.isFavorite() ? "Aus Favoriten entfernen" : "Zu Favoriten");
		}
		float strength = star.to(module.isFavorite(), Anim.FAST);
		if (strength > 0) {
			canvas.shadow(starX - 4, middle - 4, 8, 8, 4, 6, Colors.fade(ThemeManager.WARNING, 0.5F * strength));
		}
		canvas.icon(module.isFavorite() ? Icon.STAR_FILLED : Icon.STAR, starX, middle, 12 + 2 * strength * (1 - strength) * 4, Colors.mix(overStar ? ThemeManager.TEXT : ThemeManager.FAINT, ThemeManager.WARNING, strength));
		if (showCategory && !fromRight) {
			canvas.textCentered(UiFont.MEDIUM, 9.5F, module.category().title(), starX + 12, middle, module.category().color());
		}
		return start;
	}

	private float keyX;
	private float starX;
	private float metaY;

	private float keyWidth() {
		return module.key() == Module.NO_KEY ? 20 : UiFont.SEMIBOLD.width(KeyState.name(module.key()), 9) + 28;
	}

	/** Middle of the star (used by the in-game test). */
	float[] starCenter() {
		return new float[] {starX, metaY};
	}

	float[] keyCenter() {
		return new float[] {keyX + keyWidth() / 2 - 2, metaY};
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
		if (button == 0 && mouseX > x + width - PADDING - ToggleSwitch.WIDTH - 8 && (list || mouseY < y + 40) || button == 2) {
			toggle();
			return true;
		}
		if (Math.abs(mouseY - metaY) <= 9) {
			if (Math.abs(mouseX - starX) <= 8) {
				module.setFavorite(!module.isFavorite());
				SoundFx.menu("click");
				NovaClient.config().changed();
				return true;
			}
			if (mouseX >= keyX - 3 && mouseX < keyX + keyWidth()) {
				grid.openWithKey(module);
				return true;
			}
		}
		grid.open(module);
		return true;
	}
}
