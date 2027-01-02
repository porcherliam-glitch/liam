package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.novaclient.Modules;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientLevel.class)
abstract class ClientLevelFlashMixin {
	@ModifyReturnValue(method = "getSkyFlashTime", at = @At("RETURN"))
	private int nova$noFlash(int ticks) {
		return Modules.NO_WEATHER.flashes() ? 0 : ticks;
	}
}
