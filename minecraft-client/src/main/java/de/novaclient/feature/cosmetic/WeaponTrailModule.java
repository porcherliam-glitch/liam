package de.novaclient.feature.cosmetic;

import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import com.mojang.blaze3d.systems.RenderSystem;
import de.novaclient.fx.HeldItems;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** A veil of light behind the blade when you strike. */
public final class WeaponTrailModule extends Module {
	private static final int STEPS = 8;

	private final ModeSetting type = mode("type", "Art", "Lichtbogen", "Feuer", "Regenbogen", "Feine Linie");
	private final NumberSetting length = number("length", "Länge (%)", 100, 30, 250, 10);
	private final NumberSetting strength = number("strength", "Stärke (%)", 80, 10, 100, 5);
	private final ThemedColor color = themedColor();

	public WeaponTrailModule() {
		super("weapon_trail", "Astral Weapon Trails", Category.COSMETICS, "Leuchtende Spur hinter deiner Waffe beim Zuschlagen.");
	}

	/** How long a cut stays visible. */
	public float seconds() {
		return 0.20F * length.asFloat() / 100;
	}

	private int colorAt(float age) {
		return switch (type.index()) {
			case 1 -> Colors.mix(0xFFFFF0B0, 0xFFFF3A10, Math.min(1, age * 1.4F));
			case 2 -> Colors.fromHsv(AnimationManager.time() * 0.35F + age * 0.6F, 0.75F, 1, 1);
			default -> color.followsTheme().on() ? ThemeManager.accentWave(age * 2.5F) : color.own().argb();
		};
	}

	public void draw(WorldCanvas canvas, Deque<HeldItems.Cut> cuts) {
		if (cuts.size() < 2) {
			return;
		}
		Matrix4f back = new Matrix4f(RenderSystem.getModelViewMatrix()).invert();
		float now = AnimationManager.time();
		List<HeldItems.Cut> list = new ArrayList<>(cuts);
		for (int i = 1; i < list.size(); i++) {
			HeldItems.Cut from = list.get(i - 1);
			HeldItems.Cut to = list.get(i);
			// A pause between two strikes is no cut.
			if (from.time() - to.time() > 0.25F) {
				continue;
			}
			HeldItems.Cut before = list.get(Math.max(0, i - 2));
			HeldItems.Cut after = list.get(Math.min(list.size() - 1, i + 1));
			HeldItems.Cut previous = from;
			for (int step = 1; step <= STEPS; step++) {
				float share = (float) step / STEPS;
				HeldItems.Cut next = new HeldItems.Cut(curve(before.low(), from.low(), to.low(), after.low(), share), curve(before.high(), from.high(), to.high(), after.high(), share),
						from.time() + (to.time() - from.time()) * share);
				segment(canvas, back, previous, next, Math.min(1, (now - previous.time()) / seconds()), Math.min(1, (now - next.time()) / seconds()));
				previous = next;
			}
		}
	}

	/** A round path through all points (Catmull-Rom), so that few pictures per second do not give corners. */
	private static Vector3f curve(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float t) {
		float t2 = t * t;
		float t3 = t2 * t;
		return new Vector3f(a).mul(-0.5F * t3 + t2 - 0.5F * t)
				.add(new Vector3f(b).mul(1.5F * t3 - 2.5F * t2 + 1))
				.add(new Vector3f(c).mul(-1.5F * t3 + 2 * t2 + 0.5F * t))
				.add(new Vector3f(d).mul(0.5F * t3 - 0.5F * t2));
	}

	private void segment(WorldCanvas canvas, Matrix4f back, HeldItems.Cut a, HeldItems.Cut b, float ageA, float ageB) {
		float power = strength.asFloat() / 100;
		int colorA = Colors.fade(colorAt(ageA), visible(ageA) * power);
		int colorB = Colors.fade(colorAt(ageB), visible(ageB) * power);
		Vector3f lowA = back.transformPosition(new Vector3f(a.low()));
		Vector3f highA = back.transformPosition(new Vector3f(a.high()));
		Vector3f lowB = back.transformPosition(new Vector3f(b.low()));
		Vector3f highB = back.transformPosition(new Vector3f(b.high()));
		if (type.index() != 3) {
			canvas.face(Shape.SWEEP, lowA, highA, highB, lowB, colorA, colorA, colorB, colorB, 0.9F, type.index() * 3.7F);
			return;
		}
		// Only a bright line along the path of the tip
		Vector3f innerA = new Vector3f(highA).lerp(lowA, 0.10F);
		Vector3f innerB = new Vector3f(highB).lerp(lowB, 0.10F);
		Vector3f outerA = new Vector3f(highA).lerp(lowA, -0.04F);
		Vector3f outerB = new Vector3f(highB).lerp(lowB, -0.04F);
		canvas.face(Shape.RIBBON, innerA, outerA, outerB, innerB, colorA, colorA, colorB, colorB, 0.9F, 0);
	}

	/** Soft at both ends: it grows out of the blade and fades behind it. */
	private static float visible(float age) {
		float start = Math.min(1, age / 0.14F);
		return start * start * (3 - 2 * start) * (1 - age) * (1 - age * 0.4F);
	}
}
