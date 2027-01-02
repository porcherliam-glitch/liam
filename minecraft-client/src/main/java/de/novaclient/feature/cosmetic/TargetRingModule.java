package de.novaclient.feature.cosmetic;

import de.novaclient.fx.Combat;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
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

	private final ModeSetting type = mode("type", "Art", "Ring", "Magiekreis", "Geister", "Kristall", "Rahmen", "Doppelhelix", "Käfig aus Licht", "Totenköpfe", "Sternenkranz", "Schwerter", "Scanner", "Krone");
	private final NumberSetting size = number("size", "Größe (%)", 100, 60, 200, 10);
	private final NumberSetting speed = number("speed", "Tempo (%)", 100, 20, 300, 10);
	private final BoolSetting health = bool("health", "Farbe zeigt das Leben (grün bis rot)", false);
	private final BoolSetting floor = bool("floor", "Lichtkreis am Boden dazu", true);
	private final ThemedColor color = themedColor();
	private final Anim left = new Anim(1);
	private final Anim visible = new Anim(0);
	private final Matrix4f marker = new Matrix4f();
	private LivingEntity shown;
	private float time;

	public TargetRingModule() {
		super("target_ring", "TargetAura", Category.COSMETICS, "Zwölf Arten, deinen Gegner zu markieren: Ring, Geister, Doppelhelix, Käfig, Schwerter, Krone (Circle ESP, Ghost ESP).");
	}

	private int colorAt(float phase) {
		if (health.on()) {
			float share = left.get();
			return share > 0.5F ? Colors.mix(0xFFFFC857, 0xFF4BE08A, share * 2 - 1) : Colors.mix(0xFFFF4D5E, 0xFFFFC857, share * 2);
		}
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
		left.glide(Mth.clamp(shown.getHealth() / Math.max(1, shown.getMaxHealth()), 0, 1), 8);
		float radius = (shown.getBbWidth() * 0.75F + 0.25F) * size.asFloat() / 100 * (1.6F - 0.6F * strength);
		if (floor.on() && type.index() != 1) {
			float beat = 0.5F + 0.5F * Mth.sin(time * 3);
			canvas.ground(Shape.GLOW, feet.x, feet.y + 0.03, feet.z, radius * 1.7F, 0, Colors.fade(colorAt(0), (0.30F + 0.15F * beat) * strength), 1, 0.1F, 0, 0);
			canvas.ground(Shape.RING, feet.x, feet.y + 0.035, feet.z, radius * 1.45F, 0, Colors.fade(colorAt(1), 0.55F * strength), 1, 0.93F, 0.025F, 0);
		}
		switch (type.index()) {
			case 0 -> drawRing(canvas, feet, radius, height, strength);
			case 5 -> drawHelix(canvas, feet, radius, height, strength);
			case 6 -> drawCage(canvas, feet, radius, height, strength);
			case 7 -> {
				for (int i = 0; i < 4; i++) {
					float angle = time * 1.6F + i * Mth.HALF_PI;
					double y = feet.y + height * 0.62 + 0.12 * Mth.sin(time * 2.2F + i * 1.7F);
					double x = feet.x + Mth.cos(angle) * radius * 1.15;
					double z = feet.z + Mth.sin(angle) * radius * 1.15;
					canvas.glow(x, y, z, 0.40F, Colors.fade(colorAt(i), 0.45F * strength));
					canvas.billboard(Shape.SKULL, x, y, z, 0.19F * size.asFloat() / 100, 0.15F * Mth.sin(time * 3 + i), Colors.fade(Colors.mix(colorAt(i), 0xFFFFFFFF, 0.65F), strength), 0.12F, 0, 0, 0);
				}
			}
			case 8 -> {
				for (int i = 0; i < 9; i++) {
					float angle = time * 1.1F + i * Mth.TWO_PI / 9;
					double y = feet.y + height * 0.5 + 0.16 * Mth.sin(angle * 3);
					canvas.place(marker, feet.x + Mth.cos(angle) * radius * 1.1, y, feet.z + Mth.sin(angle) * radius * 1.1).rotateY(-angle + Mth.HALF_PI).rotateZ(time * 1.4F + i).scale(0.11F * size.asFloat() / 100 * strength);
					canvas.draw(Model3d.STAR_SMALL, marker, health.on() ? colorAt(0) : 0xFFFFD65A, time, 1, false);
				}
				canvas.ground(Shape.RING, feet.x, feet.y + height * 0.5, feet.z, radius * 1.25F, 0, Colors.fade(colorAt(0), 0.5F * strength), 1, 0.88F, 0.02F, 0);
			}
			case 9 -> {
				// Swords of light that point at the opponent and come closer with every beat
				for (int i = 0; i < 5; i++) {
					float angle = time * 0.9F + i * Mth.TWO_PI / 5;
					float away = radius * (1.75F - 0.28F * Math.max(0, Mth.sin(time * 4 + i * 1.2F)));
					canvas.place(marker, feet.x + Mth.cos(angle) * away, feet.y + height * 0.62, feet.z + Mth.sin(angle) * away).rotateY(-angle).rotateZ(Mth.HALF_PI).scale(0.74F * size.asFloat() / 100 * strength);
					canvas.draw(Model3d.NOVA_BLADE, marker, colorAt(i), time, 1, true);
				}
			}
			case 10 -> {
				float share = 0.5F + 0.5F * Mth.sin(time * 2.4F);
				double y = feet.y + height * share;
				canvas.ground(Shape.DISC, feet.x, y, feet.z, radius * 1.15F, 0, Colors.fade(colorAt(0), 0.26F * strength), 1, 0.5F, 0, 0);
				canvas.ground(Shape.HEX, feet.x, y + 0.004, feet.z, radius * 1.35F, time * 0.6F, Colors.fade(colorAt(0), strength), 1, 0.86F, 0.03F, 0);
				canvas.throughWalls(true);
				canvas.billboard(Shape.BRACKETS, feet.x, feet.y + height / 2, feet.z, height * 0.44F + 0.25F, 0, Colors.fade(colorAt(1), 0.8F * strength), 0.2F, 0, 0, 0);
				canvas.throughWalls(false);
			}
			case 11 -> {
				double y = feet.y + height + 0.34 + 0.05 * Mth.sin(time * 2.2F);
				canvas.draw(Model3d.CROWN, canvas.place(marker, feet.x, y, feet.z).rotateY(time * 1.1F).scale(0.20F * size.asFloat() / 100 * strength), colorAt(0), time, 1, false);
				canvas.glow(feet.x, y + 0.1, feet.z, 0.55F, Colors.fade(0xFFFFC857, 0.35F * strength));
			}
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

	/** Two threads of light that wind around the body. */
	private void drawHelix(WorldCanvas canvas, Vec3 feet, float radius, float height, float strength) {
		for (int thread = 0; thread < 2; thread++) {
			Vec3 before = null;
			for (int i = 0; i <= 44; i++) {
				float share = i / 44F;
				float angle = share * 9 - time * 3.2F + thread * Mth.PI;
				float wide = radius * (0.85F + 0.15F * Mth.sin(share * Mth.PI));
				Vec3 at = new Vec3(feet.x + Mth.cos(angle) * wide, feet.y + height * 1.05 * share, feet.z + Mth.sin(angle) * wide);
				if (before != null) {
					int tint = Colors.fade(colorAt(share * 3 + thread * 2), strength * Mth.sin(Math.min(1, share * 1.02F) * Mth.PI));
					canvas.ribbon(before, at, 0.055F, 0.055F, tint, tint, 1);
				}
				before = at;
			}
			float run = (time * 0.55F + thread * 0.5F) % 1;
			float angle = run * 9 - time * 3.2F + thread * Mth.PI;
			canvas.glow(feet.x + Mth.cos(angle) * radius, feet.y + height * 1.05 * run, feet.z + Mth.sin(angle) * radius, 0.26F, Colors.fade(0xFFFFFFFF, strength * Mth.sin(run * Mth.PI)));
		}
	}

	/** Upright bars with a ring at both ends. */
	private void drawCage(WorldCanvas canvas, Vec3 feet, float radius, float height, float strength) {
		float wide = radius * 1.1F;
		float high = height * 1.08F * strength;
		for (int i = 0; i < 8; i++) {
			float angle = time * 0.8F + i * Mth.TWO_PI / 8;
			Vec3 low = new Vec3(feet.x + Mth.cos(angle) * wide, feet.y + 0.04, feet.z + Mth.sin(angle) * wide);
			int tint = Colors.fade(colorAt(i * 0.5F), strength * (0.65F + 0.35F * Mth.sin(time * 5 + i * 2)));
			canvas.ribbon(low, low.add(0, high, 0), 0.026F, 0.026F, tint, tint, 1);
		}
		for (int level = 0; level < 3; level++) {
			canvas.ground(Shape.RING, feet.x, feet.y + 0.05 + high * level / 2, feet.z, wide * 1.12F, 0, Colors.fade(colorAt(level), strength * (level == 1 ? 0.5F : 1)), 1, 0.89F, 0.03F, 0);
		}
	}
}
