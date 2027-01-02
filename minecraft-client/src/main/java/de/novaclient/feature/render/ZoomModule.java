package de.novaclient.feature.render;

import java.util.Locale;

import de.novaclient.fx.ScreenOverlay;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.render.UiFont;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.HitResult;
import org.lwjgl.glfw.GLFW;

public final class ZoomModule extends Module implements ScreenOverlay {
	private final NumberSetting strength = number("strength", "Stärke", 4, 1.5, 30, 0.5);
	private final NumberSetting speed = number("speed", "Tempo beim Heranzoomen", 12, 2, 40, 1);
	private final BoolSetting wheel = bool("wheel", "Mausrad ändert die Stärke", true);
	private final BoolSetting mouse = bool("mouse", "Maus wird langsamer", true);
	private final ModeSetting scope = mode("scope", "Rand beim Zoomen", "Ohne", "Weicher dunkler Rand", "Fernglas", "Zielfernrohr");
	private final BoolSetting meters = bool("meters", "Entfernung und Stärke zeigen", true);
	private final BoolSetting film = bool("film", "Weiche Kamera wie im Film", false);
	private final BoolSetting toggle = bool("toggle", "Taste nur antippen statt halten", false);
	private float wheelFactor = 1;
	private float current = 1;
	private boolean zooming;
	private boolean wasHeld;
	private boolean smoothBefore;

	public ZoomModule() {
		super("zoom", "Zoom", Category.RENDER, "Taste halten, um heranzuzoomen, mit Fernglas, Zielfernrohr und Entfernungsmesser.");
		defaults(true, GLFW.GLFW_KEY_C);
	}

	@Override
	public boolean worksWhileHeld() {
		return true;
	}

	@Override
	public void alwaysTick(Minecraft client) {
		boolean held = isKeyHeld(client);
		boolean now = toggle.on() ? held && !wasHeld ? !zooming : zooming && isEnabled() : held;
		wasHeld = held;
		if (now != zooming) {
			zooming = now;
			wheelFactor = 1;
			if (film.on() || !now) {
				if (now) {
					smoothBefore = client.options.smoothCamera;
				}
				client.options.smoothCamera = now || smoothBefore && film.on();
			}
		}
	}

	public boolean isZooming() {
		return zooming;
	}

	/** Called by the mouse mixin. Returns true if the wheel was used. */
	public boolean onScroll(double amount) {
		if (!zooming || !wheel.on() || amount == 0) {
			return false;
		}
		wheelFactor = Mth.clamp(wheelFactor * (amount > 0 ? 1.18F : 1 / 1.18F), 1.2F / strength.asFloat(), 60 / strength.asFloat());
		return true;
	}

	/** Called for every picture. */
	public void frame(float seconds) {
		float target = zooming ? 1 / Math.max(1.1F, strength.asFloat() * wheelFactor) : 1;
		current += (target - current) * (1 - (float) Math.exp(-seconds * speed.asFloat()));
		if (Math.abs(current - target) < 0.0005F) {
			current = target;
		}
	}

	/** Multiplier for the field of view, 1 when not zooming. */
	public float factor() {
		return current;
	}

	/** Multiplier for the speed of the mouse. */
	public float mouseFactor() {
		return mouse.on() ? current : 1;
	}

	@Override
	public void renderScreen(Canvas canvas, Minecraft client, float width, float height, float partialTick) {
		// Grows with the zoom, so it comes and goes softly.
		float target = Math.max(1.1F, strength.asFloat() * wheelFactor);
		float share = Mth.clamp((1 - current) / (1 - 1 / target), 0, 1);
		if (share < 0.02F) {
			return;
		}
		float x = width / 2;
		float y = height / 2;
		int dark = Colors.fade(0xFF000000, share);
		if (scope.index() == 1) {
			canvas.gradientX(0, 0, width * 0.28F, height, 0, Colors.fade(dark, 0.62F), 0x00000000);
			canvas.gradientX(width * 0.72F, 0, width * 0.28F, height, 0, 0x00000000, Colors.fade(dark, 0.62F));
			canvas.gradientY(0, 0, width, height * 0.25F, 0, Colors.fade(dark, 0.45F), 0x00000000);
			canvas.gradientY(0, height * 0.75F, width, height * 0.25F, 0, 0x00000000, Colors.fade(dark, 0.45F));
		} else if (scope.index() >= 2) {
			float radius = height * 0.43F;
			boolean two = scope.index() == 2;
			float aside = two ? radius * 0.62F : 0;
			// Everything outside of the round view: a ring so thick that it covers the whole screen
			hole(canvas, x, y, radius, aside, width, height, dark);
			for (int i = two ? -1 : 0; i <= (two ? 1 : 0); i += 2) {
				canvas.arc(x + i * aside, y, radius + 3, 4, 0, 1, Colors.fade(0xFF2A2D3A, share), Colors.fade(0xFF11131C, share));
				canvas.arc(x + i * aside, y, radius, 1, 0, 1, Colors.fade(ThemeManager.accent(0), 0.8F * share), Colors.fade(ThemeManager.accent(1), 0.8F * share));
			}
			if (!two) {
				int line = Colors.fade(0xFF0A0B10, 0.85F * share);
				canvas.rect(x - radius, y - 0.6F, radius - 12, 1.2F, 0, line);
				canvas.rect(x + 12, y - 0.6F, radius - 12, 1.2F, 0, line);
				canvas.rect(x - 0.6F, y - radius, 1.2F, radius - 12, 0, line);
				canvas.rect(x - 0.6F, y + 12, 1.2F, radius - 12, 0, line);
				for (int i = 1; i <= 5; i++) {
					float mark = radius * i / 6.5F + 8;
					canvas.rect(x - 4, y + mark, 8, 1, 0, line);
					canvas.rect(x - mark, y - 4, 1, 8, 0, line);
					canvas.rect(x + mark, y - 4, 1, 8, 0, line);
				}
				canvas.circle(x, y, 1.4F, Colors.fade(ThemeManager.ERROR, share));
			}
		}
		if (meters.on()) {
			HitResult seen = client.player.pick(300, partialTick, false);
			double away = seen.getType() == HitResult.Type.MISS ? -1 : seen.getLocation().distanceTo(client.player.getEyePosition(partialTick));
			String text = String.format(Locale.GERMANY, "%.1fx", 1 / Math.max(0.01F, current)) + (away < 0 ? "" : "   ·   " + Math.round(away) + " m");
			float wide = UiFont.SEMIBOLD.width(text, 12) + 26;
			float top = y + Math.min(height * 0.36F, 250);
			canvas.rect(x - wide / 2, top, wide, 24, 12, Colors.fade(0xFF0A0B12, 0.78F * share));
			canvas.outlineGradient(x - wide / 2, top, wide, 24, 12, canvas.hairline(), Colors.fade(ThemeManager.accent(0), 0.8F * share), Colors.fade(0xFFFFFFFF, 0.15F * share));
			canvas.textMiddle(UiFont.SEMIBOLD, 12, text, x, top + 12, Colors.fade(0xFFFFFFFF, share));
		}
	}

	/** Covers the screen except for one or two circles, made of thin strips. */
	private static void hole(Canvas canvas, float x, float y, float radius, float aside, float width, float height, int color) {
		canvas.rect(0, 0, width, y - radius, 0, color);
		canvas.rect(0, y + radius, width, height - y - radius, 0, color);
		float step = Math.max(1, 2 / canvas.pixelsPerUnit());
		for (float at = -radius; at < radius; at += step) {
			float half = (float) Math.sqrt(Math.max(0, radius * radius - (at + step / 2) * (at + step / 2)));
			float left = x - aside - half;
			float right = x + aside + half;
			canvas.rect(0, y + at, left, step, 0, color);
			canvas.rect(right, y + at, width - right, step, 0, color);
			if (aside > half) {
				canvas.rect(x - aside + half, y + at, 2 * (aside - half), step, 0, color);
			}
		}
	}

	/** True while black covers most of the screen. */
	public boolean coversScreen() {
		return isEnabled() && isZooming() && scope.index() >= 2;
	}
}
