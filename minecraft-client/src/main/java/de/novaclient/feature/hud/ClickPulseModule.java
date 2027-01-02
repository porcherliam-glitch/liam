package de.novaclient.feature.hud;

import java.util.Arrays;

import de.novaclient.module.HudModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Canvas;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.EntityHitResult;

/** A ring of light around the crosshair for every click. */
public final class ClickPulseModule extends HudModule {
	private static final float SIZE = 120;

	private final ModeSetting form = mode("form", "Form", "Ring", "Doppelring", "Strahlen", "Funken");
	private final BoolSetting hits = bool("hits", "Nur bei Treffern", false);
	private final BoolSetting own = bool("own", "Rechtsklick in der zweiten Farbe", true);
	private final NumberSetting size = number("size", "Größe (%)", 100, 40, 200, 10);
	private final NumberSetting strength = number("strength", "Stärke (%)", 80, 10, 100, 5);
	private final float[] starts = new float[8];
	private final boolean[] second = new boolean[8];
	private int next;

	public ClickPulseModule() {
		super("click_pulse", "Click Pulse", "Jeder Klick schickt Licht vom Fadenkreuz aus: Ring, Strahlen oder Funken.", 0.5, 0.5, false);
		Arrays.fill(starts, -100);
	}

	/** Called by the mouse mixin. */
	public void onPress(int button) {
		boolean hit = Minecraft.getInstance().hitResult instanceof EntityHitResult;
		if (isEnabled() && button < 2 && (!hits.on() || hit && button == 0)) {
			starts[next] = AnimationManager.time();
			second[next] = button == 1;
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
		for (int i = 0; i < starts.length; i++) {
			float age = preview ? AnimationManager.time() % 1 : (AnimationManager.time() - starts[i]) / 0.45F;
			if (age < 0 || age >= 1) {
				continue;
			}
			float eased = 1 - (1 - age) * (1 - age) * (1 - age);
			float radius = Math.min(SIZE / 2 - 4, (6 + 46 * eased) * size.asFloat() / 100);
			int tint = Colors.fade(own.on() && second[i] ? ThemeManager.accent(1) : ThemeManager.accent(eased * 0.5F), (1 - age) * strength.asFloat() / 100);
			switch (form.index()) {
				case 2 -> {
					for (int ray = 0; ray < 8; ray++) {
						float angle = ray * Mth.PI / 4 + i * 0.3F;
						float inner = radius * 0.55F;
						canvas.line(SIZE / 2 + Mth.sin(angle) * inner, SIZE / 2 - Mth.cos(angle) * inner, SIZE / 2 + Mth.sin(angle) * radius, SIZE / 2 - Mth.cos(angle) * radius, 2.4F * (1 - age), 0, tint);
					}
				}
				case 3 -> {
					for (int spark = 0; spark < 10; spark++) {
						float angle = spark * 0.628F + (i * 37 + spark * 53) % 10 * 0.12F;
						float away = radius * (0.6F + (spark * 29 + i * 13) % 10 * 0.05F);
						float x = SIZE / 2 + Mth.sin(angle) * away;
						float y = SIZE / 2 - Mth.cos(angle) * away + age * age * 10;
						canvas.shadow(x - 2, y - 2, 4, 4, 2, 4, tint);
						canvas.circle(x, y, 1.9F * (1 - age), Colors.mix(tint, Colors.fade(0xFFFFFFFF, 1 - age), 0.5F));
					}
				}
				default -> {
					canvas.outline(SIZE / 2 - radius, SIZE / 2 - radius, radius * 2, radius * 2, radius, 1 + 2.5F * (1 - age), tint);
					canvas.shadow(SIZE / 2 - radius, SIZE / 2 - radius, radius * 2, radius * 2, radius, 10, Colors.fade(tint, 0.12F));
					if (form.index() == 1) {
						float inner = radius * 0.62F;
						canvas.outline(SIZE / 2 - inner, SIZE / 2 - inner, inner * 2, inner * 2, inner, 1 + 1.5F * (1 - age), Colors.fade(tint, 0.7F));
					}
				}
			}
			if (preview) {
				return;
			}
		}
	}
}
