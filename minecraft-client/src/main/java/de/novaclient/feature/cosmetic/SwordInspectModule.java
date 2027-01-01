package de.novaclient.feature.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.novaclient.module.Category;
import de.novaclient.module.OneShotModule;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/** Turns the item in your hand in front of your eyes, once per key press. */
public final class SwordInspectModule extends OneShotModule {
	private final NumberSetting seconds = number("seconds", "Dauer (Sek.)", 2.2, 1, 5, 0.1);
	private final ModeSetting style = mode("style", "Bewegung", "Drehung", "Überschlag", "Wurf in die Luft");
	private float start = -100;

	public SwordInspectModule() {
		super("sword_inspect", "Sword Inspect", Category.COSMETICS, "Eigene Taste: dreht dein Schwert und zeigt es von allen Seiten.");
	}

	@Override
	protected boolean step(Minecraft client, int step) {
		start = AnimationManager.time();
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
		switch (style.index()) {
			case 1 -> {
				pose.mulPose(Axis.ZP.rotationDegrees(20 * lift));
				pose.mulPose(Axis.XP.rotationDegrees(-720 * turn));
			}
			case 2 -> {
				pose.translate(0, 0.75F * Mth.sin(turn * Mth.PI), 0);
				pose.mulPose(Axis.ZP.rotationDegrees(35 * lift));
				pose.mulPose(Axis.XP.rotationDegrees(-1080 * turn));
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
