package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.novaclient.Modules;
import net.minecraft.client.renderer.BiomeColors;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BiomeColors.class)
abstract class BiomeColorsMixin {
	@ModifyReturnValue(method = "getAverageWaterColor", at = @At("RETURN"))
	private static int nova$waterColor(int color) {
		return Modules.WATER_COLOR.change(color);
	}
}
