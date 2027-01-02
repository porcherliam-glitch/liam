package de.novaclient.mixin;

import de.novaclient.Modules;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FishingHook.class)
abstract class FishingHookMixin {
	/** A rod that caught you does not pull. */
	@Inject(method = "pullEntity", at = @At("HEAD"), cancellable = true)
	private void nova$hold(Entity entity, CallbackInfo info) {
		if (entity instanceof LocalPlayer && Modules.ANTI_KNOCKBACK.ignoresRods()) {
			info.cancel();
		}
	}
}
