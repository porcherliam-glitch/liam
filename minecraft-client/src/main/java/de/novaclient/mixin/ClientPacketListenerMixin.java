package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import de.novaclient.Modules;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
	@WrapWithCondition(method = "handleEntityEvent", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/particle/ParticleEngine;createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;I)V"))
	private boolean nova$totemEffect(ParticleEngine engine, Entity entity, ParticleOptions particle, int ticks) {
		return !Modules.TOTEM.onPop(entity);
	}
}
