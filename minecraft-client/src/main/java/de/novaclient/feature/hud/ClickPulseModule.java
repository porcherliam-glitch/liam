package de.novaclient.feature.hud;

import java.util.Arrays;

import de.novaclient.module.HudModule;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;

/** A ring of light around the crosshair for every click. */
public final class ClickPulseModule extends HudModule {
	private static final float SIZE = 120;

	private final NumberSetting strength = number("strength", "Stärke (%)", 80, 10, 100, 5);
	private final float[] starts = new float[8];
	private int next;

	public ClickPulseModule() {
		super("click_pulse", "Click Pulse", "Jeder Klick schickt einen Lichtring vom Fadenkreuz aus.", 0.5, 0.5, false);
		Arrays.fill(starts, -100);
	}

	/** Called by the mouse mixin. */
	public void onPress(int button) {
		if (isEnabled() && button < 2) {
			starts[next] = AnimationManager.time();
			next = (next + 1) % starts.length;
		}
	}

	@Override
	public float width(Minecraft client, boolean preview) {
		return SIZE;
	}

	@Override
	public float height(Minecraft client, boolean preview) {
		return SIZE;
	}

	@Override
	public void draw(Canvas canvas, Minecraft client, float width, float height, boolean preview) {
		for (float start : starts) {
			float age = preview ? AnimationManager.time() % 1 : (AnimationManager.time() - start) / 0.45F;
			if (age < 0 || age >= 1) {
				continue;
			}
			float eased = 1 - (1 - age) * (1 - age) * (1 - age);
			float radius = 6 + 46 * eased;
			int tint = Colors.fade(ThemeManager.accent(eased), (1 - age) * strength.asFloat() / 100);
			canvas.outline(SIZE / 2 - radius, SIZE / 2 - radius, radius * 2, radius * 2, radius, 1 + 2.5F * (1 - age), tint);
			canvas.shadow(SIZE / 2 - radius, SIZE / 2 - radius, radius * 2, radius * 2, radius, 10, Colors.fade(tint, 0.12F));
			if (preview) {
				return;
			}
		}
	}
}
