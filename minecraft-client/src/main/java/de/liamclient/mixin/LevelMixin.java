package de.liamclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.liamclient.Modules;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Level.class)
abstract class LevelMixin {
	@ModifyReturnValue(method = "getRainLevel", at = @At("RETURN"))
	private float liamclient$noRain(float level) {
		return ((Level) (Object) this).isClientSide() && Modules.NO_WEATHER.isEnabled() ? 0.0F : level;
	}
}
