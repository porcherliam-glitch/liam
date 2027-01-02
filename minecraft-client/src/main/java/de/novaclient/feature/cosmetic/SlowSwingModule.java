package de.novaclient.feature.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Your hits look slow and heavy, in many styles. The speed of the real hits stays the same. */
public final class SlowSwingModule extends Module {
	private final NumberSetting duration = number("duration", "Dauer des Schlags (Ticks)", 18, 4, 60, 1);
	private final ModeSetting style = mode("style", "Bewegung", "Langsam und schwer", "Weiter Bogen", "Von oben herab", "Stich nach vorne", "Wirbel", "Überschlag", "Block und Schlag (1.7)", "Gleiten", "Samurai-Zug", "Kreuzschlag", "Peitsche", "Bohrer", "Hammer");
	private final ModeSetting curve = mode("curve", "Verlauf", "Weich", "Schnell rein, langsam raus", "Gleichmäßig", "Mit Schwung zurück");
	private final NumberSetting size = number("size", "Größe der Bewegung (%)", 100, 20, 200, 5);
	private final BoolSetting whole = bool("whole", "Schlag immer zu Ende zeigen", true);
	private final BoolSetting tools = bool("tools", "Auch beim Abbauen", false);
	private final BoolSetting alternate = bool("alternate", "Abwechselnd von links und rechts", true);
	private final BoolSetting camera = bool("camera", "Kamera schwingt leicht mit", false);

	private float start = -100;
	private int side = 1;
	private boolean normal;

	public SlowSwingModule() {
		super("slow_swing", "Slow Hit Animation", Category.COSMETICS, "Langsame, schwere Schlag-Animation in 13 Stilen, vom Samurai-Zug bis zum Hammer (nur Optik).");
	}

	/** Called when the hand starts to swing. */
	public void onSwing(Minecraft client) {
		boolean digging = client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK && client.options.keyAttack.isDown();
		normal = digging && !tools.on();
		if (!isEnabled() || normal || whole.on() && progress() < 1) {
			return;
		}
		start = AnimationManager.time();
		side = alternate.on() ? -side : 1;
	}

	/** From 0 to 1, or 1 if nothing swings. */
	public float progress() {
		return Math.min(1, (AnimationManager.time() - start) / (duration.asFloat() / 20));
	}

	/** True if this module draws the swing, so that the game must not. */
	public boolean isSwinging() {
		return isEnabled() && progress() < 1;
	}

	/** True if the animation of the game must not be seen. */
	public boolean replaces() {
		return isEnabled() && (!normal || isSwinging());
	}

	private float eased() {
		float t = progress();
		return switch (curve.index()) {
			case 1 -> 1 - (1 - t) * (1 - t) * (1 - t);
			case 2 -> t;
			case 3 -> t < 0.5F ? 4 * t * t * t : 1 + 2.7F * (float) Math.pow(t - 1, 3) + 1.7F * (float) Math.pow(t - 1, 2);
			default -> t * t * (3 - 2 * t);
		};
	}

	/** @param hand 1 for the right arm, -1 for the left */
	public void apply(PoseStack pose, int hand) {
		float t = eased();
		float s = size.asFloat() / 100;
		// Out and back again
		float wave = Mth.sin(t * Mth.PI) * s;
		float hit = Mth.sin(Mth.sqrt(Math.max(0, t)) * Mth.PI) * s;
		switch (style.index()) {
			case 1 -> {
				pose.translate(hand * -0.55F * wave, 0.10F * wave, -0.22F * wave);
				pose.mulPose(Axis.YP.rotationDegrees(hand * 78 * wave));
				pose.mulPose(Axis.ZP.rotationDegrees(hand * (30 + 24 * side) * wave));
				pose.mulPose(Axis.XP.rotationDegrees(-24 * wave));
			}
			case 2 -> {
				float lift = Mth.clamp(t * 3, 0, 1) * Mth.clamp((1 - t) * 2.2F, 0, 1) * s;
				float fall = Mth.clamp((t - 0.30F) * 3.2F, 0, 1) * Mth.clamp((1 - t) * 2.5F, 0, 1) * s;
				pose.translate(hand * -0.14F * lift, 0.34F * lift - 0.30F * fall, -0.20F * fall);
				pose.mulPose(Axis.XP.rotationDegrees(38 * lift - 132 * fall));
			}
			case 3 -> {
				float back = Mth.sin(Mth.clamp(t * 2.4F, 0, 1) * Mth.PI) * s;
				float push = Mth.sin(Mth.clamp((t - 0.28F) * 1.4F, 0, 1) * Mth.PI) * s;
				pose.translate(hand * -0.20F * push, 0.10F * push, 0.05F * back - 0.55F * push);
				pose.mulPose(Axis.XP.rotationDegrees(-62 * push + 12 * back));
			}
			case 4 -> {
				pose.translate(hand * -0.18F * wave, 0.16F * wave, -0.10F * wave);
				pose.translate(0, 0.20F, 0);
				pose.mulPose(Axis.ZP.rotationDegrees(hand * 360 * t));
				pose.mulPose(Axis.YP.rotationDegrees(hand * 40 * wave));
				pose.translate(0, -0.20F, 0);
			}
			case 5 -> {
				pose.translate(0, 0.24F * wave, -0.14F * wave);
				pose.translate(0, 0.20F, 0);
				pose.mulPose(Axis.XP.rotationDegrees(-360 * t));
				pose.translate(0, -0.20F, 0);
			}
			case 6 -> {
				pose.translate(hand * -0.16F, 0.14F + 0.05F * wave, 0);
				pose.mulPose(Axis.YP.rotationDegrees(hand * (24 + 26 * wave)));
				pose.mulPose(Axis.ZP.rotationDegrees(hand * 46));
				pose.mulPose(Axis.XP.rotationDegrees(-34 - 52 * hit));
			}
			case 8 -> {
				// Drawn from the hip, across the picture, and back
				float draw = Mth.clamp(t * 3.2F, 0, 1);
				float cut = Mth.clamp((t - 0.22F) * 3.4F, 0, 1);
				float home = Mth.clamp((t - 0.62F) * 2.7F, 0, 1);
				float out = (draw - home) * s;
				cut = cut * cut * (3 - 2 * cut) * (1 - home) * s;
				pose.translate(hand * (0.10F * out - 0.85F * cut), -0.10F * out + 0.26F * cut, -0.16F * out);
				pose.mulPose(Axis.ZP.rotationDegrees(hand * (-70 * out + 118 * cut)));
				pose.mulPose(Axis.YP.rotationDegrees(hand * (-30 * out + 74 * cut)));
				pose.mulPose(Axis.XP.rotationDegrees(-34 * out));
			}
			case 9 -> {
				// Two cuts in one swing, the second one the other way round
				float first = Mth.sin(Mth.clamp(t * 2, 0, 1) * Mth.PI) * s;
				float second = Mth.sin(Mth.clamp(t * 2 - 1, 0, 1) * Mth.PI) * s;
				pose.translate(hand * -0.42F * (first + second), 0.12F * first - 0.04F * second, -0.20F * (first + second));
				pose.mulPose(Axis.YP.rotationDegrees(hand * 54 * (first + second)));
				pose.mulPose(Axis.ZP.rotationDegrees(hand * (62 * first - 58 * second)));
				pose.mulPose(Axis.XP.rotationDegrees(-36 * (first + second)));
			}
			case 10 -> {
				float back = Mth.sin(Mth.clamp(t * 2.6F, 0, 1) * Mth.PI) * s;
				float snap = Mth.clamp((t - 0.34F) * 5, 0, 1);
				snap = snap * (1 - Mth.clamp((t - 0.58F) * 2.4F, 0, 1)) * s;
				float shiver = snap * Mth.sin(t * 60) * 0.06F;
				pose.translate(hand * (0.18F * back - 0.30F * snap), 0.18F * back + 0.05F * snap + shiver, 0.14F * back - 0.42F * snap);
				pose.mulPose(Axis.XP.rotationDegrees(46 * back - 104 * snap));
				pose.mulPose(Axis.ZP.rotationDegrees(hand * 22 * snap));
			}
			case 11 -> {
				float push = Mth.sin(t * Mth.PI) * s;
				pose.translate(hand * -0.26F * push, 0.16F * push, -0.50F * push);
				pose.mulPose(Axis.XP.rotationDegrees(-72 * push));
				pose.translate(0, 0.12F, 0);
				pose.mulPose(Axis.YP.rotationDegrees(hand * 720 * t));
				pose.translate(0, -0.12F, 0);
			}
			case 12 -> {
				// Slowly up, a short rest, and down with all its weight
				float lift = Mth.clamp(t * 2.1F, 0, 1);
				lift = lift * lift * (3 - 2 * lift);
				float fall = Mth.clamp((t - 0.56F) * 7, 0, 1);
				float home = Mth.clamp((t - 0.80F) * 5, 0, 1);
				float shake = fall > 0.95F ? Mth.sin((t - 0.70F) * 90) * 0.02F * (1 - home) : 0;
				lift *= (1 - fall) * s;
				fall *= (1 - home) * s;
				pose.translate(hand * (-0.10F * lift - 0.20F * fall), 0.44F * lift - 0.30F * fall + shake, 0.10F * lift - 0.24F * fall);
				pose.mulPose(Axis.XP.rotationDegrees(58 * lift - 106 * fall));
				pose.mulPose(Axis.ZP.rotationDegrees(hand * 10 * fall));
			}
			case 7 -> {
				pose.translate(hand * -0.30F * wave, 0.20F * wave * side, -0.30F * wave);
				pose.mulPose(Axis.YP.rotationDegrees(hand * 30 * wave));
				pose.mulPose(Axis.ZP.rotationDegrees(hand * 55 * wave * side));
			}
			default -> {
				pose.translate(hand * -0.30F * wave, 0.06F * wave, -0.26F * hit);
				pose.mulPose(Axis.XP.rotationDegrees(-78 * wave));
				pose.mulPose(Axis.YP.rotationDegrees(hand * 26 * wave));
				pose.mulPose(Axis.ZP.rotationDegrees(hand * 18 * wave));
			}
		}
	}

	/** Degrees by which the camera leans, read by the mixin of the view. */
	public float lean() {
		return camera.on() && isSwinging() ? Mth.sin(eased() * Mth.PI) * 1.6F * side * size.asFloat() / 100 : 0;
	}
}
