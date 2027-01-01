package de.novaclient.feature.cosmetic;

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

	private final ModeSetting type = mode("type", "Art", "Flammen", "Magie", "Blitze");
	private final NumberSetting size = number("size", "Größe (%)", 100, 40, 200, 10);
	private final BoolSetting both = bool("both", "Auch zweite Hand", true);
	private final ThemedColor color = themedColor();
	private final Matrix4f place = new Matrix4f();

	public FlameHandsModule() {
		super("flame_hands", "Flame Hands", Category.COSMETICS, "Deine Hände stehen in Flammen, leuchten magisch oder sprühen Blitze.");
	}

	public void draw(WorldCanvas canvas) {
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
		float scale = size.asFloat() / 100;
		int tint = color.argb();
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
}
