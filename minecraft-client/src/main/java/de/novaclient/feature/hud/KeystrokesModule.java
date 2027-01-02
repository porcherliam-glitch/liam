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
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.util.Mth;

/** Shows WASD, both mouse buttons and the jump key and lights them up while pressed. */
public final class KeystrokesModule extends HudModule {
	private static final float KEY = 29;
	private static final float GAP = 3;
	private static final float WIDTH = 3 * KEY + 2 * GAP;
	private static final float BAR = 17;

	private final BoolSetting mouse = bool("mouse", "Maustasten mit CPS", true);
	private final BoolSetting space = bool("space", "Leertaste", true);
	private final BoolSetting sneak = bool("sneak", "Schleichen und Sprinten", false);
	private final BoolSetting aim = bool("aim", "Mausbewegung zeigen", false);
	private final BoolSetting arrows = bool("arrows", "Eigene Tastenbelegung zeigen", false);
	private final ModeSetting press = mode("press", "Gedrückt", "Farbverlauf", "Weiß", "Nur Leuchten", "Welle");
	private final NumberSetting fade = number("fade", "Tempo des Leuchtens", 14, 4, 40, 1);
	private final Map<KeyMapping, Anim> lights = new HashMap<>();
	/** When a key was pressed last, for the wave. */
	private final Map<KeyMapping, Float> pressed = new HashMap<>();
	private float lastYaw = Float.NaN;
	private float lastPitch;
	private final Anim aimX = new Anim(0);
	private final Anim aimY = new Anim(0);

	public KeystrokesModule() {
		super("keystrokes", "Tastenanzeige", "Gedrückte Tasten und Maustasten.", 0.008, 0.7, true);
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		return WIDTH;
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return 2 * KEY + GAP + (mouse.on() ? KEY + GAP : 0) + (space.on() ? BAR + GAP : 0) + (sneak.on() ? BAR + GAP : 0) + (aim.on() ? 54 + GAP : 0);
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
			canvas.rect(WIDTH / 2 - 16 - 4 * light, y + BAR / 2 - 1, 32 + 8 * light, 2, 1, Colors.mix(ThemeManager.MUTED, ThemeManager.onAccent(), light));
			y += BAR + GAP;
		}
		if (sneak.on()) {
			float half = (WIDTH - GAP) / 2;
			key(canvas, options.keyShift, "", null, 0, y, half, BAR);
			key(canvas, options.keySprint, "", null, half + GAP, y, half, BAR);
			canvas.textMiddle(UiFont.SEMIBOLD, 8, "Schleichen", half / 2, y + BAR / 2, ThemeManager.TEXT);
			canvas.textMiddle(UiFont.SEMIBOLD, 8, "Sprint", half + GAP + half / 2, y + BAR / 2, ThemeManager.TEXT);
			y += BAR + GAP;
		}
		if (aim.on()) {
			plate(canvas, 0, y, WIDTH, 54, 9);
			if (client.player != null) {
				float yaw = client.player.getYRot();
				float pitch = client.player.getXRot();
				if (!Float.isNaN(lastYaw)) {
					aimX.set(Mth.clamp(aimX.get() + (yaw - lastYaw) * 1.1F, -38, 38));
					aimY.set(Mth.clamp(aimY.get() + (pitch - lastPitch) * 1.1F, -21, 21));
				}
				lastYaw = yaw;
				lastPitch = pitch;
			}
			float dotX = WIDTH / 2 + aimX.glide(0, 7);
			float dotY = y + 27 + aimY.glide(0, 7);
			canvas.circle(WIDTH / 2, y + 27, 1.2F, 0x50FFFFFF);
			canvas.line(WIDTH / 2, y + 27, dotX, dotY, 1.6F, 0, Colors.fade(ThemeManager.accent(0), 0.6F));
			canvas.shadow(dotX - 4, dotY - 4, 8, 8, 4, 7, Colors.fade(ThemeManager.accent(0), 0.8F));
			canvas.circle(dotX, dotY, 3.2F, 0xFFFFFFFF);
		}
	}

	private float key(Canvas canvas, KeyMapping mapping, String label, String small, float x, float y, float width, float height) {
		float light = lights.computeIfAbsent(mapping, key -> new Anim(0)).to(mapping.isDown(), fade.asFloat());
		if (arrows.on() && small == null && !label.isEmpty()) {
			label = mapping.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
			label = label.length() > 3 ? label.substring(0, 3) : label;
		}
		if (mapping.isDown()) {
			if (pressed.getOrDefault(mapping, -1F) < 0) {
				pressed.put(mapping, AnimationManager.time());
			}
		}
		// A pressed key sinks in a little.
		canvas.save();
		canvas.scale(1 - 0.06F * light, x + width / 2, y + height / 2);
		plate(canvas, x, y, width, height, 8);
		if (press.index() == 3) {
			float start = pressed.getOrDefault(mapping, -1F);
			float age = start < 0 ? 1 : (AnimationManager.time() - start) / 0.38F;
			float reach = Math.max(width, height) * (0.35F + 1.1F * Math.min(1, age));
			canvas.spot(x, y, width, height, 8, 0, x + width / 2, y + height / 2, reach, Colors.fade(ThemeManager.accent(0), light));
			canvas.outline(x, y, width, height, 8, canvas.hairline() * 1.5F, Colors.fade(Colors.mix(ThemeManager.accent(0), 0xFFFFFFFF, 0.4F), light));
		}
		if (!mapping.isDown() && light < 0.02F) {
			pressed.remove(mapping);
		}
		if (light > 0 && press.index() != 3) {
			canvas.shadow(x + 3, y + 3, width - 6, height - 6, 8, 9, Colors.fade(ThemeManager.primary(), 0.45F * light));
			if (press.index() == 0) {
				canvas.gradientDiagonal(x, y, width, height, 8, Colors.fade(ThemeManager.accent(0), light), Colors.fade(ThemeManager.accent(0.8F), light));
				canvas.gradientY(x, y, width, height / 2, 8, Colors.fade(0xFFFFFFFF, 0.18F * light), 0x00FFFFFF);
			} else if (press.index() == 1) {
				canvas.rect(x, y, width, height, 8, Colors.fade(0xFFF2F3FA, light));
			} else {
				canvas.outline(x, y, width, height, 8, canvas.hairline() * 2, Colors.fade(ThemeManager.accent(0), light));
			}
		}
		int color = Colors.mix(ThemeManager.TEXT, press.index() == 1 ? 0xFF14151F : press.index() == 2 ? ThemeManager.accent(0) : ThemeManager.onAccent(), light);
		float middle = y + height / 2;
		canvas.textMiddle(UiFont.SEMIBOLD, small == null ? 13 : 10, label, x + width / 2, small == null ? middle : middle - 5, color);
		if (small != null) {
			canvas.textMiddle(UiFont.MEDIUM, 8.5F, small, x + width / 2, middle + 6.5F, Colors.mix(ThemeManager.MUTED, color, light));
		}
		canvas.restore();
		return light;
	}
}
