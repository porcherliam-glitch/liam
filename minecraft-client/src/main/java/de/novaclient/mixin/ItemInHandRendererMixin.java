package de.novaclient.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import de.novaclient.Modules;
import de.novaclient.fx.HeldItems;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
abstract class ItemInHandRendererMixin {
	// The fourth number is how far the hand is lowered.
	@ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 3)
	private float nova$steadyHand(float lowered, @Local(argsOnly = true) AbstractClientPlayer player) {
		return Modules.SLOW_SWING.isSwinging() ? 0 : Modules.VIEW_MODEL.lowered(lowered, player);
	}

	@Inject(method = "swingArm", at = @At("HEAD"), cancellable = true)
	private void nova$swing(float progress, PoseStack pose, int side, HumanoidArm arm, CallbackInfo info) {
		if (Modules.SLOW_SWING.replaces()) {
			if (Modules.SLOW_SWING.isSwinging()) {
				Modules.SLOW_SWING.apply(pose, side);
			}
			info.cancel();
		} else if (Modules.VIEW_MODEL.swing(pose, progress, side)) {
			info.cancel();
		}
	}

	@Inject(method = "renderArmWithItem", at = @At("HEAD"))
	private void nova$moveHand(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand, float swing,
			ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo info) {
		pose.pushPose();
		Modules.VIEW_MODEL.apply(pose, hand);
		if (hand == InteractionHand.MAIN_HAND) {
			Modules.OLD_HITTING.apply(pose);
			Modules.SWORD_INSPECT.apply(pose);
		}
		HeldItems.onHand(pose.last().pose(), hand == InteractionHand.MAIN_HAND, (hand == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT));
	}

	@Inject(method = "renderArmWithItem", at = @At("RETURN"))
	private void nova$restoreHand(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand, float swing,
			ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo info) {
		pose.popPose();
	}
}
