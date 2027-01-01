package de.novaclient.feature.cosmetic;

import de.novaclient.fx.Combat;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.Anim;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Shows who you are fighting. */
public final class TargetRingModule extends Module implements WorldEffect {
	private static final int SEGMENTS = 48;

	private final ModeSetting type = mode("type", "Art", "Ring", "Magiekreis", "Geister", "Kristall", "Rahmen");
	private final NumberSetting size = number("size", "Größe (%)", 100, 60, 200, 10);
	private final NumberSetting speed = number("speed", "Tempo (%)", 100, 20, 300, 10);
	private final ThemedColor color = themedColor();
	private final Anim visible = new Anim(0);
	private final Matrix4f marker = new Matrix4f();
	private LivingEntity shown;
	private float time;

	public TargetRingModule() {
		super("target_ring", "TargetAura", Category.COSMETICS, "Ring, Magiekreis, Geister oder Kristall bei deinem Gegner (Circle ESP, Ghost ESP).");
	}

	private int colorAt(float phase) {
		return color.followsTheme().on() ? ThemeManager.accentWave(phase) : color.own().argb();
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		LivingEntity target = Combat.target();
		if (target != null) {
			shown = target;
		}
		float strength = visible.to(target != null, Anim.NORMAL);
		if (shown == null || strength <= 0.01F) {
			shown = null;
			return;
		}
		time += AnimationManager.delta() * speed.asFloat() / 100;
		Vec3 feet = shown.getPosition(partialTick);
		float height = shown.getBbHeight();
		float radius = (shown.getBbWidth() * 0.75F + 0.25F) * size.asFloat() / 100 * (1.6F - 0.6F * strength);
		switch (type.index()) {
			case 0 -> drawRing(canvas, feet, radius, height, strength);
			case 1 -> canvas.ground(Shape.RUNE, feet.x, feet.y + 0.05, feet.z, radius * 1.9F, 0, Colors.fade(colorAt(0), strength), 1, 0, 0, time);
			case 2 -> drawSpirits(canvas, feet, radius, height, strength);
			case 3 -> {
				// A cut stone that turns above the head
				float scale = 0.24F * size.asFloat() / 100 * strength;
				double y = feet.y + height + 0.62 + 0.07 * Mth.sin(time * 2.4F);
				canvas.draw(Model3d.CRYSTAL, canvas.place(marker, feet.x, y, feet.z).rotateY(time * 1.8F).scale(scale, scale * 1.15F, scale), colorAt(0), time, 1, false);
				canvas.glow(feet.x, y, feet.z, scale * 2.6F, Colors.fade(colorAt(0), 0.35F * strength));
			}
			default -> {
				canvas.throughWalls(true);
				canvas.billboard(Shape.BRACKETS, feet.x, feet.y + height / 2, feet.z, (height * 0.42F + 0.25F) * size.asFloat() / 100 * (1.6F - 0.6F * strength),
						Mth.sin(time * 1.6F) * 0.9F, Colors.fade(colorAt(0), strength), 0.15F, 0, 0, 0);
			}
		}
	}

	/** A band that moves up and down and leaves a veil of light behind. */
	private void drawRing(WorldCanvas canvas, Vec3 feet, float radius, float height, float strength) {
		float swing = Mth.sin(time * 2.2F);
		float middle = height * (0.5F + 0.5F * swing);
		float veil = -Mth.cos(time * 2.2F) * 0.55F * Math.min(1, height / 1.8F);
		canvas.model(feet.x, feet.y + middle, feet.z);
		for (int i = 0; i < SEGMENTS; i++) {
			float a = Mth.TWO_PI * i / SEGMENTS;
			float b = Mth.TWO_PI * (i + 1) / SEGMENTS;
			float ax = Mth.cos(a) * radius;
			float az = Mth.sin(a) * radius;
			float bx = Mth.cos(b) * radius;
			float bz = Mth.sin(b) * radius;
			int ca = colorAt(a * 2);
			int cb = colorAt(b * 2);
			canvas.face(Shape.SOLID, new Vector3f(ax, 0, az), new Vector3f(ax, veil, az), new Vector3f(bx, veil, bz), new Vector3f(bx, 0, bz),
					Colors.fade(ca, 0.5F * strength), Colors.fade(ca, 0), Colors.fade(cb, 0), Colors.fade(cb, 0.5F * strength), 1, 0);
			canvas.face(Shape.RIBBON, new Vector3f(ax, -0.045F, az), new Vector3f(ax, 0.045F, az), new Vector3f(bx, 0.045F, bz), new Vector3f(bx, -0.045F, bz),
					Colors.fade(ca, strength), Colors.fade(ca, strength), Colors.fade(cb, strength), Colors.fade(cb, strength), 1, 0);
		}
		canvas.endModel();
	}

	/** Three lights circling around the target, each with a tail. */
	private void drawSpirits(WorldCanvas canvas, Vec3 feet, float radius, float height, float strength) {
		for (int spirit = 0; spirit < 3; spirit++) {
			for (int i = 0; i < 26; i++) {
				float back = i / 26F;
				float at = time * 3.4F - back * 1.5F + spirit * Mth.TWO_PI / 3;
				double y = feet.y + height * (0.5 + 0.38 * Mth.sin(at * 0.7F + spirit * 2));
				canvas.glow(feet.x + Mth.cos(at) * radius, y, feet.z + Mth.sin(at) * radius, (0.24F - 0.18F * back) * Math.max(0.7F, height / 1.9F),
						Colors.fade(colorAt(spirit + back * 2), strength * (1 - back) * 0.75F));
			}
		}
	}
}
