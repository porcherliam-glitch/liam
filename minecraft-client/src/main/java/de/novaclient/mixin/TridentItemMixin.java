package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import de.novaclient.Modules;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TridentItem.class)
abstract class TridentItemMixin {
	@ModifyExpressionValue(method = {"use", "releaseUsing"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isInWaterOrRain()Z"))
	private boolean nova$dry(boolean wet, @Local(argsOnly = true) Level level) {
		return wet || level.isClientSide() && Modules.TRIDENT_BOOST.worksDry();
	}

	@WrapOperation(method = "releaseUsing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;push(DDD)V"))
	private void nova$boost(Player player, double x, double y, double z, Operation<Void> original) {
		double strength = player instanceof LocalPlayer ? Modules.TRIDENT_BOOST.strength() : 1;
		if (player instanceof LocalPlayer you) {
			Modules.TRIDENT_BOOST.onLaunch(you);
			y += Modules.TRIDENT_BOOST.up();
		}
		original.call(player, x * strength, y * strength, z * strength);
	}
}
