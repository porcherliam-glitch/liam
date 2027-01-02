package de.novaclient.feature.cosmetic;

import de.novaclient.fx.Combat;
import de.novaclient.fx.HeldItems;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Your hands burn, but it does not hurt. */
public final class FlameHandsModule extends Module {
	private static final int SPARKS = 16;

	private final ModeSetting type = mode("type", "Art", "Flammen", "Magie", "Blitze", "Eis", "Kirschblüten", "Schatten", "Herzen");
	private final NumberSetting size = number("size", "Größe (%)", 100, 40, 200, 10);
	private final NumberSetting strength = number("strength", "Helligkeit (%)", 100, 20, 150, 10);
	private final ModeSetting when = mode("when", "Wann", "Immer", "Nur im Kampf");
	private final Anim shown = new Anim(0);
	private final BoolSetting both = bool("both", "Auch zweite Hand", true);
	private final ThemedColor color = themedColor();
	private final Matrix4f place = new Matrix4f();

	public FlameHandsModule() {
		super("flame_hands", "Flame Hands", Category.COSMETICS, "Deine Hände stehen in Flammen, leuchten magisch, sprühen Blitze, frieren ein oder verlieren Blüten.");
	}

	public void draw(WorldCanvas canvas) {
		float visible = shown.to(when.index() == 0 || Combat.target() != null, 6);
		if (visible < 0.02F) {
			return;
		}
		burn(canvas, HeldItems.hand(true), 0);
		Minecraft client = Minecraft.getInstance();
		if (both.on() && client.player != null && !client.player.getOffhandItem().isEmpty()) {
			burn(canvas, HeldItems.hand(false), 7);
		}
	}

	private void burn(WorldCanvas canvas, Vector3f hand, int seed) {
		if (hand == null) {
			return;
		}
		float time = AnimationManager.time();
		float scale = size.asFloat() / 100 * (0.4F + 0.6F * shown.get());
		int tint = Colors.fade(switch (type.index()) {
			case 3 -> Colors.mix(color.argb(), 0xFF9FE8FF, 0.7F);
			case 4 -> 0xFFFF9CC4;
			case 5 -> Colors.mix(color.argb(), 0xFF1A0A2A, 0.45F);
			case 6 -> 0xFFFF5C86;
			default -> color.argb();
		}, Math.min(1, strength.asFloat() / 100));
		Vector3f up = canvas.up();
		Vector3f right = canvas.right();
		canvas.glow(hand.x, hand.y, hand.z, 0.42F * scale, Colors.fade(tint, 0.30F));
		if (type.index() == 0) {
			for (int i = 0; i < 3; i++) {
				float sway = Mth.sin(time * 3 + i * 2 + seed);
				canvas.axes(place, hand.x + right.x * (i - 1) * 0.075F * scale, hand.y + right.y * (i - 1) * 0.075F * scale, hand.z + right.z * (i - 1) * 0.075F * scale)
						.rotateZ(sway * 0.10F - (i - 1) * 0.16F).translate(0, (i == 1 ? 0.085F : 0.03F) * scale, 0)
						.rotateY(i * 2.1F).scale((i == 1 ? 0.125F : 0.085F) * scale);
				canvas.draw(Model3d.FIRE, place, tint, time + i * 1.7F, 1, false);
			}
		}
		for (int i = 0; i < SPARKS; i++) {
			float age = (time * (0.7F + 0.05F * (i % 5)) + i * 0.381F + seed) % 1;
			if (type.index() >= 3) {
				drift(canvas, hand, up, right, scale, tint, i, age, time, seed);
				continue;
			}
			float angle = i * 2.4F + seed + (type.index() == 1 ? time * 1.6F : Mth.sin(time * 2 + i) * 0.5F);
			float away = (type.index() == 1 ? 0.16F : 0.05F + 0.11F * (i % 3) / 2F * (1 - age * 0.5F)) * scale;
			float x = Mth.cos(angle) * away;
			float y = (type.index() == 1 ? Mth.sin(angle) * away * 0.7F + 0.04F : age * 0.34F - 0.05F) * scale;
			double px = hand.x + right.x * x + up.x * y;
			double py = hand.y + right.y * x + up.y * y;
			double pz = hand.z + right.z * x + up.z * y;
			float fade = type.index() == 1 ? 0.5F + 0.5F * Mth.sin(time * 4 + i) : 1 - age;
			if (type.index() == 2) {
				// Short flashes between random places
				if (((int) (time * 18) * 31 + i * 17) % 5 == 0) {
					float jump = ((int) (time * 18) * 13 + i * 29) % 628 / 100F;
					Vec3 from = new Vec3(px, py, pz);
					Vec3 to = from.add((right.x * Mth.cos(jump) + up.x * Mth.sin(jump)) * 0.14 * scale, (right.y * Mth.cos(jump) + up.y * Mth.sin(jump)) * 0.14 * scale,
							(right.z * Mth.cos(jump) + up.z * Mth.sin(jump)) * 0.14 * scale);
					canvas.ribbon(from, to, 0.006F * scale, 0.002F * scale, 0xFFFFFFFF, tint, 1);
					canvas.glow(px, py, pz, 0.05F * scale, tint);
				}
			} else {
				canvas.billboard(Shape.SPARK, px, py, pz, (0.030F - 0.014F * age) * scale, time * 2 + i, Colors.fade(Colors.mix(0xFFFFFFFF, tint, 0.35F + 0.65F * age), fade), 1, 0, 0, 0);
			}
		}
	}

	/** Snow, petals, smoke or hearts that circle around the hand and leave it. */
	private void drift(WorldCanvas canvas, Vector3f hand, Vector3f up, Vector3f right, float scale, int tint, int i, float age, float time, int seed) {
		float angle = i * 2.4F + seed + time * (type.index() == 5 ? 0.8F : 1.5F);
		float away = (0.07F + 0.13F * age) * scale;
		float x = Mth.cos(angle) * away;
		float y = (Mth.sin(angle) * 0.05F + (type.index() == 3 || type.index() == 4 ? 0.10F - age * 0.22F : age * 0.30F - 0.05F)) * scale;
		Shape shape = switch (type.index()) {
			case 3 -> Shape.SNOW;
			case 4 -> Shape.PETAL;
			case 5 -> Shape.SMOKE;
			default -> Shape.HEART;
		};
		float big = (type.index() == 5 ? 0.085F : 0.026F) * scale * Mth.sin(age * Mth.PI);
		canvas.billboard(shape, hand.x + right.x * x + up.x * y, hand.y + right.y * x + up.y * y, hand.z + right.z * x + up.z * y, big, type.index() == 6 ? 0.3F * Mth.sin(time * 3 + i) : age * 4 + i,
				Colors.fade(Colors.mix(0xFFFFFFFF, tint, type.index() == 5 ? 1 : 0.35F + 0.5F * age), (type.index() == 5 ? 0.6F : 1) * (1 - age)), type.index() == 5 ? 0.25F : 0.9F, 0, 0, 0);
	}
}
