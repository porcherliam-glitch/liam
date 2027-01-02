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
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** A veil of light behind the blade when you strike. */
public final class WeaponTrailModule extends Module {
	private static final int STEPS = 8;

	private final ModeSetting type = mode("type", "Art", "Lichtbogen", "Feuer", "Regenbogen", "Feine Linie", "Eis", "Kirschblüte", "Gold", "Galaxie", "Zwei Farben");
	private final NumberSetting length = number("length", "Länge (%)", 100, 30, 250, 10);
	private final NumberSetting strength = number("strength", "Stärke (%)", 80, 10, 100, 5);
	private final BoolSetting edge = bool("edge", "Helle Kante an der Spitze", true);
	private final BoolSetting drops = bool("drops", "Funken fallen von der Klinge", true);
	private final ThemedColor color = themedColor();

	public WeaponTrailModule() {
		super("weapon_trail", "Astral Weapon Trails", Category.COSMETICS, "Leuchtende Spur hinter deiner Waffe beim Zuschlagen in neun Arten, mit heller Kante und Funken.");
	}

	/** How long a cut stays visible. */
	public float seconds() {
		return 0.20F * length.asFloat() / 100;
	}

	private int colorAt(float age) {
		return switch (type.index()) {
			case 1 -> Colors.mix(0xFFFFF0B0, 0xFFFF3A10, Math.min(1, age * 1.4F));
			case 2 -> Colors.fromHsv(AnimationManager.time() * 0.35F + age * 0.6F, 0.75F, 1, 1);
			case 4 -> Colors.mix(0xFFF2FCFF, 0xFF4AB8FF, Math.min(1, age * 1.3F));
			case 5 -> Colors.mix(0xFFFFE4EF, 0xFFFF5A9E, Math.min(1, age * 1.3F));
			case 6 -> Colors.mix(0xFFFFF6CF, 0xFFE08A1E, Math.min(1, age * 1.3F));
			case 7 -> Colors.mix(Colors.mix(0xFFFFD9F2, 0xFF9A5BFF, Math.min(1, age * 2)), 0xFF2A5BFF, Mth.clamp(age * 2 - 0.8F, 0, 1));
			case 8 -> Colors.mix(ThemeManager.primary(), ThemeManager.secondary(), Mth.clamp(age * 1.6F - 0.2F, 0, 1));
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
				if (drops.on() && step == STEPS) {
					drop(canvas, back, next, i, Math.min(1, (now - next.time()) / seconds()));
				}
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
			if (!edge.on()) {
				return;
			}
			colorA = Colors.mix(colorA, Colors.fade(0xFFFFFFFF, (colorA >>> 24) / 255F), 0.65F);
			colorB = Colors.mix(colorB, Colors.fade(0xFFFFFFFF, (colorB >>> 24) / 255F), 0.65F);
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

	/** A few sparks that leave the tip and fall. Their place only depends on the cut, so they need no memory. */
	private void drop(WorldCanvas canvas, Matrix4f back, HeldItems.Cut cut, int number, float age) {
		if (age >= 1) {
			return;
		}
		int seed = Float.floatToIntBits(cut.time()) * 31;
		if ((seed >>> 4) % 3 == 0) {
			return;
		}
		float along = 0.35F + (seed >>> 8 & 255) / 255F * 0.65F;
		Vector3f at = back.transformPosition(new Vector3f(cut.low()).lerp(cut.high(), along));
		Vector3f up = canvas.up();
		float fall = age * age * 0.16F;
		canvas.billboard(type.index() == 5 ? Shape.PETAL : type.index() == 4 ? Shape.SNOW : type.index() == 1 ? Shape.FLAME : Shape.SPARK, at.x - up.x * fall, at.y - up.y * fall, at.z - up.z * fall, 0.026F * (1 - age * 0.5F), age * 4 + number,
				Colors.fade(Colors.mix(0xFFFFFFFF, colorAt(age), 0.5F), 1 - age), 1, 0, 0, number);
	}
}
