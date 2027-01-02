package de.novaclient.mixin;

import java.util.Optional;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.novaclient.Modules;
import de.novaclient.util.ServerClock;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
	@Shadow
	private ClientLevel level;

	@Shadow
	public abstract void handleMoveEntity(ClientboundMoveEntityPacket packet);

	@Shadow
	public abstract void handleEntityPositionSync(ClientboundEntityPositionSyncPacket packet);

	@WrapWithCondition(method = "handleEntityEvent", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/particle/ParticleEngine;createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;I)V"))
	private boolean nova$totemEffect(ParticleEngine engine, Entity entity, ParticleOptions particle, int ticks) {
		return !Modules.TOTEM.onPop(entity);
	}

	@Inject(method = "handleBlockUpdate", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V"))
	private void nova$blockChange(ClientboundBlockUpdatePacket packet, CallbackInfo info) {
		Modules.MOTION_SCANNER.onChange(packet.getPos(), packet.getBlockState());
	}

	@Inject(method = "handleChunkBlocksUpdate", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V"))
	private void nova$blockChanges(ClientboundSectionBlocksUpdatePacket packet, CallbackInfo info) {
		packet.runUpdates(Modules.MOTION_SCANNER::onChange);
	}

	// The same packet comes back later through the same method.
	@Inject(method = "handleMoveEntity", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V"),
			cancellable = true)
	private void nova$laterMove(ClientboundMoveEntityPacket packet, CallbackInfo info) {
		Entity entity = packet.getEntity(level);
		Vec3 place = entity == null || !packet.hasPosition() ? null : entity.getPositionCodec().decode(packet.getXa(), packet.getYa(), packet.getZa());
		if (Modules.BACKTRACK.holds(entity, place, () -> handleMoveEntity(packet))) {
			info.cancel();
		}
	}

	@Inject(method = "handleEntityPositionSync", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V"),
			cancellable = true)
	private void nova$laterSync(ClientboundEntityPositionSyncPacket packet, CallbackInfo info) {
		if (Modules.BACKTRACK.holds(level.getEntity(packet.id()), packet.values().position(), () -> handleEntityPositionSync(packet))) {
			info.cancel();
		}
	}

	@Inject(method = "handleSetTime", at = @At("TAIL"))
	private void nova$measureServer(ClientboundSetTimePacket packet, CallbackInfo info) {
		ServerClock.onTime();
	}

	@WrapOperation(method = "handleSetEntityMotion", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;lerpMotion(Lnet/minecraft/world/phys/Vec3;)V"))
	private void nova$knockback(Entity entity, Vec3 motion, Operation<Void> original) {
		original.call(entity, entity instanceof LocalPlayer ? Modules.ANTI_KNOCKBACK.change(motion, entity.getDeltaMovement(), false) : motion);
	}

	// Explosions add their push instead of replacing the movement.
	@ModifyExpressionValue(method = "handleExplosion", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/network/protocol/game/ClientboundExplodePacket;playerKnockback()Ljava/util/Optional;"))
	private Optional<Vec3> nova$explosionKnockback(Optional<Vec3> push) {
		return push.map(vector -> Modules.ANTI_KNOCKBACK.change(vector, Vec3.ZERO, true));
	}
}
