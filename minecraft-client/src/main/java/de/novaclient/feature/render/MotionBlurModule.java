package de.novaclient.feature.render;

import de.novaclient.fx.Combat;
import de.novaclient.fx.ScreenLook;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class MotionBlurModule extends Module {
	private final NumberSetting strength = number("strength", "Stärke (%)", 50, 10, 90, 5);

	private final ModeSetting when = mode("when", "Wann", "Immer", "Stärker bei hohem Tempo", "Nur im Kampf");
	private float current;

	public MotionBlurModule() {
		super("motion_blur", "Motion Blur", Category.RENDER, "Weiche Bewegungen wie in einem Film.");
	}

	public void draw() {
		LocalPlayer player = Minecraft.getInstance().player;
		float wanted = switch (when.index()) {
			case 1 -> player == null ? 1 : (float) Math.min(1, 0.25 + player.getDeltaMovement().length() * 1.1);
			case 2 -> Combat.target() != null ? 1 : 0;
			default -> 1;
		};
		current += (wanted - current) * Math.min(1, AnimationManager.delta() * 5);
		if (current < 0.02F) {
			ScreenLook.endMotionBlur();
			return;
		}
		ScreenLook.motionBlur(strength.asFloat() / 100 * current);
	}

	@Override
	protected void onDisable(Minecraft client) {
		ScreenLook.endMotionBlur();
	}
}
