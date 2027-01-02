package de.novaclient.feature.hud;

import java.util.ArrayList;
import java.util.List;

import de.novaclient.module.HudModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.ModuleIcons;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;

/** A display with an icon and a single line of text, or a tile with a large number. */
abstract class TextHudModule extends HudModule {
	private static final float SIZE = 12;
	/** The width grows in steps, so that changing numbers do not make the box tremble. */
	private static final float STEP = 6;

	private final ModeSetting form;
	private final BoolSetting showIcon = bool("show_icon", "Symbol zeigen", true);
	private final BoolSetting colored = bool("colored", "Schrift in der Farbe des Themas", false);

	TextHudModule(String id, String name, String description, double defaultX, double defaultY, boolean on, String... moreForms) {
		super(id, name, description, defaultX, defaultY, on);
		List<String> forms = new ArrayList<>(List.of("Zeile", "Kachel"));
		forms.addAll(List.of(moreForms));
		form = mode("form", "Form", forms.toArray(new String[0]));
	}

	protected abstract String text(Minecraft client);

	/** The color of the icon, for example red for a bad connection. */
	protected int tint(Minecraft client) {
		return ThemeManager.accent(0);
	}

	protected String icon(Minecraft client) {
		return ModuleIcons.of(this);
	}

	/** Names stay equally bright; otherwise only numbers stand out. */
	protected boolean plain() {
		return false;
	}

	/** Number of the chosen form; 0 is the line, 1 the tile. */
	protected final int form() {
		return form.index();
	}

	/** Extra room on the right or below, for curves and the like. */
	protected float extraWidth() {
		return 0;
	}

	protected void drawExtra(Canvas canvas, Minecraft client, float x, float width, float height) {
	}

	private static boolean isNumber(String part) {
		return part.chars().anyMatch(Character::isDigit);
	}

	/** Walks through the words; returns the width. */
	private float words(Canvas canvas, String text, float x, float middle) {
		float at = x;
		int bright = colored.on() ? Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.3F) : ThemeManager.TEXT;
		for (String part : text.split("(?<= )(?! )")) {
			boolean strong = plain() || isNumber(part) || part.isBlank();
			UiFont font = strong ? UiFont.SEMIBOLD : UiFont.MEDIUM;
			if (canvas != null) {
				canvas.textCentered(font, strong ? SIZE : SIZE - 1, part, at, middle, strong ? bright : 0xFFA9ACBF);
			}
			at += font.width(part, strong ? SIZE : SIZE - 1);
		}
		return at - x;
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		if (form() == 1) {
			String[] parts = tileParts(client);
			return Math.max(58, Math.max(UiFont.SEMIBOLD.width(parts[0], 19), UiFont.MEDIUM.width(parts[1], 9)) + 22) + extraWidth();
		}
		return (showIcon.on() ? 39 : 20) + (float) Math.ceil(words(null, text(client), 0, 0) / STEP) * STEP + extraWidth();
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return form() == 1 ? 50 : 27;
	}

	/** The first number alone, the rest below it. */
	private String[] tileParts(Minecraft client) {
		String text = text(client).strip();
		int space = text.indexOf(' ');
		return space < 0 ? new String[] {text, name()} : new String[] {text.substring(0, space), text.substring(space).strip().replaceAll(" {2,}", "  ")};
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		int tint = tint(client);
		if (form() == 1) {
			String[] parts = tileParts(client);
			plate(canvas, 0, 0, width, height, 11);
			float middle = (width - extraWidth()) / 2;
			if (showIcon.on()) {
				canvas.icon(icon(client), width - extraWidth() - 11, 11, 10, Colors.fade(tint, 0.9F));
			}
			canvas.textMiddle(UiFont.SEMIBOLD, 19, parts[0], middle, 21, colored.on() ? Colors.mix(tint, 0xFFFFFFFF, 0.3F) : ThemeManager.TEXT);
			canvas.textMiddle(UiFont.MEDIUM, 9, parts[1], middle, 38, ThemeManager.MUTED);
			canvas.gradientX(middle - 12, height - 4.5F, 24, 1.5F, 0.75F, ThemeManager.accent(0), ThemeManager.accent(1));
		} else {
			plate(canvas, 0, 0, width, height, 9);
			if (showIcon.on()) {
				tile(canvas, icon(client), 5, 4.5F, 18, tint);
			}
			words(canvas, text(client), showIcon.on() ? 30 : 10, height / 2);
		}
		if (extraWidth() > 0) {
			drawExtra(canvas, client, width - extraWidth(), extraWidth(), height);
		}
	}
}
