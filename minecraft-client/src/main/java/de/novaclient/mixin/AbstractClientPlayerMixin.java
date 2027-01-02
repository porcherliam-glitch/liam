package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.novaclient.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractClientPlayer.class)
abstract class AbstractClientPlayerMixin {
	@ModifyReturnValue(method = "getSkin", at = @At("RETURN"))
	private PlayerSkin nova$skin(PlayerSkin skin) {
		boolean you = (Object) this == Minecraft.getInstance().player;
		AbstractClientPlayer player = (AbstractClientPlayer) (Object) this;
		PlayerSkin dressed = Modules.SKIN_PROTECT.dress(player, Modules.SKIN_CHANGER.dress(player, skin, you), you);
		return Modules.CAPE.fits(player, you) ? Modules.CAPE.dress(dressed) : dressed;
	}
}
