package de.novaclient.feature.cosmetic;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;

/** Moves, resizes and animates the hands in first person. */
public final class ViewModelModule extends Module {
	private final ModeSetting preset = mode("preset", "Vorlage", "Eigene Werte", "Klein und tief", "Weit außen", "In der Mitte", "Riesig", "Weit weg", "Schräg gehalten");
	private final NumberSetting x = number("x", "Seite", 0, -1.5, 1.5, 0.01);
	private final NumberSetting y = number("y", "Höhe", 0, -1.5, 1.5, 0.01);
	private final NumberSetting z = number("z", "Entfernung", 0, -1.5, 1.5, 0.01);
	private final NumberSetting scale = number("scale", "Größe", 1, 0.3, 2, 0.01);
	private final NumberSetting tilt = number("tilt", "Neigung (Grad)", 0, -180, 180, 1);
	private final NumberSetting turn = number("turn", "Drehung (Grad)", 0, -180, 180, 1);
	private final NumberSetting nod = number("nod", "Kippen (Grad)", 0, -180, 180, 1);
	private final ModeSetting hands = mode("hands", "Gilt für", "Beide Hände", "Nur Haupthand", "Nur zweite Hand");
	private final ModeSetting swing = mode("swing", "Schlag-Animation", "Normal", "Ruhig", "Wischer", "Stoß", "Hacken", "Drehung", "Salto", "Kleiner Ruck", "Kreis");
	private final NumberSetting sway = number("sway", "Hand schwebt sanft (%)", 0, 0, 200, 10);
	private final BoolSetting steady = bool("steady", "Hand sinkt nach einem Schlag nicht ab", true);
	private final NumberSetting swingSpeed = number("swing_speed", "Schlag-Tempo (%)", 100, 10, 400, 5);

	public ViewModelModule() {
		super("view_model", "ViewModel", Category.COSMETICS, "Position, Größe und Schlag-Animation deiner Hände, mit sechs fertigen Vorlagen.");
		for (NumberSetting own : List.of(x, y, z, scale, tilt, turn, nod)) {
			own.showIf(() -> preset.index() == 0);
		}
	}

	public void apply(PoseStack pose, InteractionHand hand) {
		if (!isEnabled() || hands.index() == 1 && hand != InteractionHand.MAIN_HAND || hands.index() == 2 && hand == InteractionHand.MAIN_HAND) {
			return;
		}
		float side = hand == InteractionHand.MAIN_HAND ? 1 : -1;
		// x, y, z, size, tilt, turn, nod
		float[] place = switch (preset.index()) {
			case 1 -> new float[] {0.10F, -0.20F, 0.10F, 0.62F, 0, 0, 0};
			case 2 -> new float[] {0.55F, -0.05F, 0.05F, 0.90F, 0, 0, 0};
			case 3 -> new float[] {-0.80F, -0.10F, 0.10F, 0.80F, 0, 0, 0};
			case 4 -> new float[] {0.15F, 0.05F, -0.15F, 1.55F, 0, 0, 0};
			case 5 -> new float[] {0.10F, 0.05F, 0.95F, 0.95F, 0, 0, 0};
			case 6 -> new float[] {-0.10F, 0.05F, 0.10F, 0.95F, 34, 18, -12};
			default -> new float[] {x.asFloat(), y.asFloat(), z.asFloat(), scale.asFloat(), tilt.asFloat(), turn.asFloat(), nod.asFloat()};
		};
		float size = place[3];
		float time = AnimationManager.time();
		float swing = sway.asFloat() / 100 * 0.022F;
		place[0] += Mth.sin(time * 1.3F) * swing;
		place[1] += Mth.sin(time * 1.9F + 1) * swing;
		// Scale around the place where the hand normally is, not around the camera.
		pose.translate(side * (0.56F + place[0] * 0.5F), -0.52F + place[1] * 0.5F, -0.72F - place[2] * 0.5F);
		pose.mulPose(Axis.ZP.rotationDegrees(-side * place[4]));
		pose.mulPose(Axis.YP.rotationDegrees(side * place[5]));
		pose.mulPose(Axis.XP.rotationDegrees(place[6]));
		pose.scale(size, size, size);
		pose.translate(-side * 0.56F, 0.52F, 0.72F);
	}

	/**
	 * Draws the swing of an item in another way.
	 *
	 * @param progress from 0 to 1
	 * @param side 1 for the right arm, -1 for the left
	 * @return false to use the normal animation
	 */
	public boolean swing(PoseStack pose, float progress, int side) {
		if (!isEnabled() || swing.index() == 0) {
			return false;
		}
		// Fast start, soft end
		float hit = Mth.sin(Mth.sqrt(progress) * Mth.PI);
		float push = Mth.sin(progress * Mth.PI);
		float ease = 1 - (1 - progress) * (1 - progress) * (1 - progress);
		switch (swing.index()) {
			case 1 -> {
				pose.translate(side * -0.08F * hit, 0.04F * hit, -0.10F * hit);
				pose.mulPose(Axis.XP.rotationDegrees(-32 * hit));
			}
			case 2 -> {
				pose.translate(side * -0.42F * hit, 0.10F * hit, -0.18F * push);
				pose.mulPose(Axis.YP.rotationDegrees(side * 62 * hit));
				pose.mulPose(Axis.ZP.rotationDegrees(side * 38 * hit));
				pose.mulPose(Axis.XP.rotationDegrees(-26 * hit));
			}
			case 3 -> {
				pose.translate(side * -0.22F * hit, 0.14F * hit, -0.62F * hit);
				pose.mulPose(Axis.XP.rotationDegrees(-58 * hit));
				pose.mulPose(Axis.YP.rotationDegrees(side * 8 * hit));
			}
			case 4 -> {
				pose.translate(side * -0.10F * hit, 0.22F * push, -0.26F * hit);
				pose.mulPose(Axis.XP.rotationDegrees(-98 * hit));
			}
			case 7 -> {
				pose.translate(side * -0.03F * hit, -0.02F * hit, -0.07F * hit);
				pose.mulPose(Axis.XP.rotationDegrees(-11 * hit));
			}
			case 8 -> {
				pose.translate(side * 0.16F * Mth.sin(ease * Mth.TWO_PI) * 0.9F, 0.16F * (1 - Mth.cos(ease * Mth.TWO_PI)), -0.16F * push);
				pose.mulPose(Axis.ZP.rotationDegrees(side * 40 * push));
			}
			case 5 -> {
				pose.translate(0, 0.16F * push, -0.12F * push);
				pose.translate(0, 0.18F, 0);
				pose.mulPose(Axis.ZP.rotationDegrees(side * 360 * ease));
				pose.translate(0, -0.18F, 0);
			}
			default -> {
				pose.translate(0, 0.20F * push, -0.16F * push);
				pose.translate(0, 0.18F, 0);
				pose.mulPose(Axis.XP.rotationDegrees(-360 * ease));
				pose.translate(0, -0.18F, 0);
			}
		}
		return true;
	}

	/** How far the hand is lowered, from 0 to 1. Lowering it after every hit would hide the animation. */
	public float lowered(float amount, Player player) {
		return isEnabled() && steady.on() && player.getAttackStrengthScale(0) < 1 ? 0 : amount;
	}

	public int swingDuration(int ticks) {
		return isEnabled() ? Math.max(1, Math.round(ticks * 100 / swingSpeed.asFloat())) : ticks;
	}
}
