package de.novaclient.ui.clickgui;

import de.novaclient.NovaClient;
import de.novaclient.config.ClientSettings;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.component.Component;
import de.novaclient.ui.component.KeyTarget;
import de.novaclient.ui.component.UiContext;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.Icon;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.ui.theme.ThemePreset;

/** A small preview of a color scheme; a click applies it. */
final class PresetTile extends Component implements KeyTarget {
	static final float HEIGHT = 74;

	private final ThemePreset preset;
	private final Anim hover = new Anim(0);
	private final Anim chosen = new Anim(0);

	PresetTile(ThemePreset preset) {
		this.preset = preset;
	}

	@Override
	public void render(UiContext ui) {
		Canvas canvas = ui.canvas();
		ClientSettings settings = ClientSettings.INSTANCE;
		boolean over = ui.isOver(this);
		if (over) {
			ui.hand();
		}
		float glow = hover.to(over, Anim.FAST);
		float strength = chosen.to(ThemePreset.matching(settings.primary(), settings.secondary(), settings.background()) == preset, Anim.NORMAL);
		canvas.rect(x, y, width, height, 11, preset.background());
		canvas.gradientDiagonal(x, y, width, height, 11, Colors.fade(preset.primary(), 0.2F + 0.1F * glow), Colors.fade(preset.secondary(), 0.05F));
		canvas.outline(x, y, width, height, 11, strength > 0.5F ? 1.5F : canvas.hairline(),
				Colors.mix(Colors.mix(ThemeManager.LINE_STRONG, 0x50FFFFFF, glow), preset.primary(), strength));
		// A tiny menu in the colors of the theme
		float left = x + 9;
		float top = y + 9;
		float wide = width - 18;
		float high = height - 37;
		canvas.shadow(left, top + 2, wide, high, 5, 8, Colors.fade(preset.primary(), 0.25F + 0.25F * glow));
		canvas.rect(left, top, wide, high, 5, Colors.mix(preset.background(), 0xFF000000, 0.18F));
		canvas.outline(left, top, wide, high, 5, canvas.hairline(), 0x22FFFFFF);
		canvas.rect(left + 4, top + 4, wide * 0.2F, 3, 1.5F, preset.primary());
		for (int i = 0; i < 3; i++) {
			canvas.rect(left + 4, top + 10 + i * 6, wide * (i == 0 ? 0.24F : 0.18F), 2.4F, 1.2F, i == 0 ? Colors.mix(preset.primary(), 0xFFFFFFFF, 0.35F) : 0x30FFFFFF);
		}
		float cards = left + wide * 0.32F;
		float card = (left + wide - 4 - cards - 6) / 3;
		for (int i = 0; i < 6; i++) {
			float cardX = cards + i % 3 * (card + 3);
			float cardY = top + 4 + i / 3 * ((high - 8) / 2 + 1);
			boolean lit = i == 0 || i == 4 || glow > 0.5F && i == 2;
			canvas.rect(cardX, cardY, card, (high - 10) / 2, 2.5F, lit ? Colors.fade(preset.primary(), 0.35F) : 0x14FFFFFF);
			canvas.gradientX(cardX + card - 7, cardY + 2.5F, 5, 2.4F, 1.2F, lit ? preset.primary() : 0x30FFFFFF, lit ? preset.secondary() : 0x30FFFFFF);
		}
		if (strength > 0) {
			canvas.circle(x + width - 16, y + height - 15, 7.5F * strength, preset.primary());
			canvas.icon(Icon.CHECK, x + width - 16, y + height - 15, 10 * strength, 0xFFFFFFFF);
		}
		canvas.textCentered(UiFont.SEMIBOLD, 11, preset.title(), x + 10, y + height - 15, Colors.mix(0xFFCDCEDC, ThemeManager.TEXT, Math.max(glow, strength)));
	}

	@Override
	public Component area() {
		return this;
	}

	@Override
	public void activate(UiContext ui) {
		ClientSettings.INSTANCE.apply(preset);
		NovaClient.config().changed();
	}

	@Override
	public boolean mousePressed(UiContext ui, double mouseX, double mouseY, int button) {
		if (!contains(mouseX, mouseY)) {
			return false;
		}
		activate(ui);
		return true;
	}
}
