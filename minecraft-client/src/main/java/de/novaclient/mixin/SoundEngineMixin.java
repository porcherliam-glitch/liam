package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import de.novaclient.Modules;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SoundEngine.class)
abstract class SoundEngineMixin {
	/** Explosions can be quieter than everything else. */
	@ModifyExpressionValue(method = "play", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/sounds/SoundInstance;getVolume()F"))
	private float nova$quietExplosions(float volume, @Local(argsOnly = true) SoundInstance sound) {
		String name = sound.getIdentifier().getPath();
		return Modules.NO_WEATHER.silences(name) ? 0 : volume * Modules.NO_EXPLOSIONS.loudness(name);
	}
}
