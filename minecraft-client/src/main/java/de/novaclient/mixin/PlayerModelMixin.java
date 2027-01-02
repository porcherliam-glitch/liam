package de.novaclient.mixin;

import de.novaclient.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
	private void nova$ownPose(AvatarRenderState state, CallbackInfo info) {
		PlayerModel model = (PlayerModel) (Object) this;
		model.head.visible = true;
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || state.id != player.getId()) {
			if (player != null && Modules.PLAYER_MODEL.changesOthers()) {
				Modules.PLAYER_MODEL.pose(model);
			}
			return;
		}
		Modules.WALK_STYLE.pose(model, state);
		Modules.IDLE_EMOTE.pose(model);
		Modules.EMOTES.pose(model);
		Modules.PLAYER_MODEL.pose(model);
		Modules.KORBLOX.pose(model);
	}
}
