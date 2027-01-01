package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.novaclient.Modules;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Level.class)
abstract class LevelMixin {
	@ModifyReturnValue(method = "getRainLevel", at = @At("RETURN"))
	private float nova$rain(float level) {
		if (!((Level) (Object) this).isClientSide()) {
			return level;
		}
		return Modules.NO_WEATHER.isEnabled() ? 0 : Modules.WEATHER_CHANGER.rain(level);
	}

	@ModifyReturnValue(method = "getThunderLevel", at = @At("RETURN"))
	private float nova$thunder(float level) {
		return ((Level) (Object) this).isClientSide() ? Modules.WEATHER_CHANGER.thunder(level) : level;
	}
}
