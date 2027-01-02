package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import de.novaclient.Modules;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector4f;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
abstract class FogRendererMixin {
	@Shadow
	protected abstract FogType getFogType(Camera camera);

	@ModifyReturnValue(method = "computeFogColor", at = @At("RETURN"))
	private Vector4f nova$fogColor(Vector4f color, Camera camera, float partialTick, ClientLevel level, int renderDistance, float darken) {
		if (getFogType(camera) != FogType.ATMOSPHERIC) {
			return color;
		}
		int own;
		if (Modules.FOG.changesColor()) {
			own = Modules.FOG.color();
		} else if (Modules.SKY.changesFog() && level.dimensionType().skybox() != DimensionType.Skybox.NONE) {
			own = Modules.SKY.fogColor();
		} else {
			return color;
		}
		return new Vector4f(ARGB.redFloat(own), ARGB.greenFloat(own), ARGB.blueFloat(own), color.w);
	}

	@Inject(method = "setupFog", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/fog/FogData;renderDistanceEnd:F",
			opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
	private void nova$fogDistance(Camera camera, int renderDistance, DeltaTracker tracker, float darken, ClientLevel level,
			CallbackInfoReturnable<Vector4f> info, @Local FogData fog) {
		if (Modules.FOG.isEnabled() && getFogType(camera) == FogType.ATMOSPHERIC) {
			Modules.FOG.change(fog);
		}
	}
}
