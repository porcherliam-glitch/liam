package de.novaclient.mixin;

import de.novaclient.Modules;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonPacketListenerImpl.class)
abstract class ClientCommonPacketListenerMixin {
	@Inject(method = "send", at = @At("HEAD"), cancellable = true)
	private void nova$holdBack(Packet<?> packet, CallbackInfo info) {
		if (Modules.BLINK.holds(packet) || Modules.FAKE_LAG.holds(packet)) {
			info.cancel();
		}
	}
}
