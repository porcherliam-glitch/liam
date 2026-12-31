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
	static final float HEIGHT = 62;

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
		canvas.gradientX(x + 10, y + 12, width - 20 - 20 * strength, 14, 7, preset.primary(), preset.secondary());
		if (strength > 0) {
			canvas.icon(Icon.CHECK, x + width - 17, y + 19, 13, Colors.fade(preset.primary(), strength));
		}
		canvas.textCentered(UiFont.SEMIBOLD, 11, preset.title(), x + 10, y + height - 17, Colors.mix(0xFFCDCEDC, ThemeManager.TEXT, Math.max(glow, strength)));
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
