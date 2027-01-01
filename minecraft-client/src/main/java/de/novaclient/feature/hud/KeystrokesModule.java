package de.novaclient.feature.hud;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import de.novaclient.Modules;
import de.novaclient.module.HudModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

/** Shows WASD, both mouse buttons and the jump key and lights them up while pressed. */
public final class KeystrokesModule extends HudModule {
	private static final float KEY = 28;
	private static final float GAP = 3;
	private static final float WIDTH = 3 * KEY + 2 * GAP;
	private static final float BAR = 17;

	private final BoolSetting mouse = bool("mouse", "Maustasten mit CPS", true);
	private final BoolSetting space = bool("space", "Leertaste", true);
	private final BoolSetting arrows = bool("arrows", "Eigene Tastenbelegung zeigen", false);
	private final ModeSetting press = mode("press", "Gedrückt", "Farbverlauf", "Weiß", "Nur Leuchten");
	private final NumberSetting fade = number("fade", "Tempo des Leuchtens", 14, 4, 40, 1);
	private final Map<KeyMapping, Anim> lights = new HashMap<>();

	public KeystrokesModule() {
		super("keystrokes", "Tastenanzeige", "Gedrückte Tasten und Maustasten.", 0.008, 0.7, true);
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		return WIDTH;
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return 2 * KEY + GAP + (mouse.on() ? KEY + GAP : 0) + (space.on() ? BAR + GAP : 0);
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		Options options = client.options;
		float step = KEY + GAP;
		key(canvas, options.keyUp, "W", null, step, 0, KEY, KEY);
		key(canvas, options.keyLeft, "A", null, 0, step, KEY, KEY);
		key(canvas, options.keyDown, "S", null, step, step, KEY, KEY);
		key(canvas, options.keyRight, "D", null, 2 * step, step, KEY, KEY);
		float y = 2 * step;
		if (mouse.on()) {
			float half = (WIDTH - GAP) / 2;
			key(canvas, options.keyAttack, "LMB", Modules.CPS.leftCps() + " CPS", 0, y, half, KEY);
			key(canvas, options.keyUse, "RMB", Modules.CPS.rightCps() + " CPS", half + GAP, y, half, KEY);
			y += step;
		}
		if (space.on()) {
			float light = key(canvas, options.keyJump, "", null, 0, y, WIDTH, BAR);
			canvas.rect(WIDTH / 2 - 16, y + BAR / 2 - 1, 32, 2, 1, Colors.mix(ThemeManager.MUTED, ThemeManager.onAccent(), light));
		}
	}

	private float key(Canvas canvas, KeyMapping mapping, String label, String small, float x, float y, float width, float height) {
		float light = lights.computeIfAbsent(mapping, key -> new Anim(0)).to(mapping.isDown(), fade.asFloat());
		if (arrows.on() && small == null && !label.isEmpty()) {
			label = mapping.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
			label = label.length() > 3 ? label.substring(0, 3) : label;
		}
		plate(canvas, x, y, width, height, 7);
		if (light > 0) {
			canvas.shadow(x + 3, y + 3, width - 6, height - 6, 7, 8, Colors.fade(ThemeManager.primary(), 0.4F * light));
			if (press.index() == 0) {
				canvas.gradientDiagonal(x, y, width, height, 7, Colors.fade(ThemeManager.accent(0), light), Colors.fade(ThemeManager.accent(0.7F), light));
			} else if (press.index() == 1) {
				canvas.rect(x, y, width, height, 7, Colors.fade(0xFFF2F3FA, light));
			} else {
				canvas.outline(x, y, width, height, 7, canvas.hairline() * 2, Colors.fade(ThemeManager.accent(0), light));
			}
		}
		int color = Colors.mix(ThemeManager.TEXT, press.index() == 1 ? 0xFF14151F : press.index() == 2 ? ThemeManager.accent(0) : ThemeManager.onAccent(), light);
		float middle = y + height / 2;
		canvas.textMiddle(UiFont.SEMIBOLD, small == null ? 13 : 10, label, x + width / 2, small == null ? middle : middle - 5, color);
		if (small != null) {
			canvas.textMiddle(UiFont.MEDIUM, 8.5F, small, x + width / 2, middle + 6.5F, Colors.mix(ThemeManager.MUTED, color, light));
		}
		return light;
	}
}
