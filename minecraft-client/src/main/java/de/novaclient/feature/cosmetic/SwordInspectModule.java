package de.novaclient.feature.cosmetic;

import java.util.concurrent.ThreadLocalRandom;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.novaclient.fx.SoundFx;
import de.novaclient.module.Category;
import de.novaclient.module.OneShotModule;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/** Turns the item in your hand in front of your eyes, once per key press. */
public final class SwordInspectModule extends OneShotModule {
	private final NumberSetting seconds = number("seconds", "Dauer (Sek.)", 2.2, 1, 5, 0.1);
	private final ModeSetting style = mode("style", "Bewegung", "Drehung", "Überschlag", "Wurf in die Luft", "Um den Finger", "Gruß mit dem Schwert", "Nah vor die Augen", "Zufällig");
	private final BoolSetting sparkle = bool("sparkle", "Mit leisem Klingen", true);
	private float start = -100;
	private int kind;

	public SwordInspectModule() {
		super("sword_inspect", "Sword Inspect", Category.COSMETICS, "Eigene Taste: zeigt dein Schwert in sechs Bewegungen, vom Salto bis zum Drehen um den Finger.");
	}

	@Override
	protected boolean step(Minecraft client, int step) {
		start = AnimationManager.time();
		kind = style.index() == 6 ? ThreadLocalRandom.current().nextInt(6) : style.index();
		if (sparkle.on()) {
			SoundFx.play("hit.clang", 0.18F, 1.5F);
		}
		return false;
	}

	/** True while the animation runs, for the test. */
	public boolean isRunning() {
		return AnimationManager.time() - start < seconds.asFloat();
	}

	public void apply(PoseStack pose) {
		float progress = (AnimationManager.time() - start) / seconds.asFloat();
		if (progress < 0 || progress >= 1) {
			return;
		}
		// Lift, turn around, show the other side, lower again
		float lift = Mth.clamp(Math.min(progress, 1 - progress) * 5, 0, 1);
		lift = lift * lift * (3 - 2 * lift);
		float turn = Mth.clamp((progress - 0.15F) / 0.7F, 0, 1);
		turn = turn * turn * (3 - 2 * turn);
		pose.translate(0.56F, -0.52F, -0.72F);
		pose.translate(-0.30F * lift, 0.20F * lift, -0.06F * lift);
		switch (kind) {
			case 1 -> {
				pose.mulPose(Axis.ZP.rotationDegrees(20 * lift));
				pose.mulPose(Axis.XP.rotationDegrees(-720 * turn));
			}
			case 2 -> {
				pose.translate(0, 0.75F * Mth.sin(turn * Mth.PI), 0);
				pose.mulPose(Axis.ZP.rotationDegrees(35 * lift));
				pose.mulPose(Axis.XP.rotationDegrees(-1080 * turn));
			}
			case 3 -> {
				pose.translate(-0.05F * lift, 0.10F * lift, 0);
				pose.mulPose(Axis.YP.rotationDegrees(78 * lift));
				pose.translate(0, 0.14F * lift, 0);
				pose.mulPose(Axis.ZP.rotationDegrees(-1440 * turn));
				pose.translate(0, -0.14F * lift, 0);
			}
			case 4 -> {
				// Upright in front of the face, then a bow to the side
				float bow = Mth.sin(Mth.clamp((progress - 0.5F) * 2.6F, 0, 1) * Mth.PI);
				pose.translate(-0.24F * lift + 0.20F * bow, 0.14F * lift - 0.16F * bow, 0.05F * lift);
				pose.mulPose(Axis.XP.rotationDegrees(24 * lift - 50 * bow));
				pose.mulPose(Axis.YP.rotationDegrees(40 * lift + 30 * bow));
			}
			case 5 -> {
				pose.translate(-0.22F * lift, 0.12F * lift, 0.22F * lift);
				pose.mulPose(Axis.ZP.rotationDegrees(78 * lift));
				pose.mulPose(Axis.YP.rotationDegrees(24 * Mth.sin(turn * Mth.TWO_PI)));
				pose.mulPose(Axis.XP.rotationDegrees(-18 * lift + 30 * Mth.sin(turn * Mth.PI)));
			}
			default -> {
				pose.mulPose(Axis.ZP.rotationDegrees(52 * lift));
				pose.mulPose(Axis.XP.rotationDegrees(-14 * lift));
				pose.mulPose(Axis.YP.rotationDegrees(360 * turn));
			}
		}
		pose.translate(-0.56F, 0.52F, 0.72F);
	}
}
