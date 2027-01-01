package de.novaclient.feature.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.ui.anim.AnimationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;

/** Holds a sword across the screen while the right mouse button is down, as in version 1.8. Only for the eye. */
public final class OldHittingModule extends Module {
	private float blocking;

	public OldHittingModule() {
		super("old_hitting", "Old Hitting", Category.COSMETICS, "Schwert blocken wie in der 1.8 (Rechtsklick, nur Optik).");
	}

	public void apply(PoseStack pose) {
		Minecraft client = Minecraft.getInstance();
		boolean wanted = isEnabled() && client.screen == null && client.options.keyUse.isDown() && client.player != null && client.player.getMainHandItem().is(ItemTags.SWORDS);
		blocking += ((wanted ? 1 : 0) - blocking) * (1 - (float) Math.exp(-AnimationManager.delta() * 18));
		if (blocking > 0.01F) {
			pose.translate(0.56F, -0.52F, -0.72F);
			pose.translate(-0.16F * blocking, 0.16F * blocking, 0.04F * blocking);
			pose.mulPose(Axis.YP.rotationDegrees(24 * blocking));
			pose.mulPose(Axis.ZP.rotationDegrees(46 * blocking));
			pose.mulPose(Axis.XP.rotationDegrees(-34 * blocking));
			pose.translate(-0.56F, 0.52F, 0.72F);
		}
	}
}
