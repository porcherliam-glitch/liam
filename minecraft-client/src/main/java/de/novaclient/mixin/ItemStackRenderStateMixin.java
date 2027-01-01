package de.novaclient.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.novaclient.fx.HeldItems;
import de.novaclient.fx.Model3d;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStackRenderState.class)
abstract class ItemStackRenderStateMixin implements HeldItems.Holder {
	@Shadow
	ItemDisplayContext displayContext;
	@Unique
	private Model3d nova$model;
	@Unique
	private boolean nova$weapon;

	@Override
	public void nova$hold(Model3d model, boolean weapon) {
		nova$model = model;
		nova$weapon = weapon;
	}

	@Inject(method = "clear", at = @At("HEAD"))
	private void nova$forget(CallbackInfo info) {
		nova$model = null;
		nova$weapon = false;
	}

	@Inject(method = "submit", at = @At("HEAD"), cancellable = true)
	private void nova$ownModel(PoseStack pose, SubmitNodeCollector collector, int light, int overlay, int outline, CallbackInfo info) {
		if ((nova$model != null || nova$weapon) && HeldItems.onDraw(nova$model, nova$weapon, displayContext, pose.last().pose(), light)) {
			info.cancel();
		}
	}
}
