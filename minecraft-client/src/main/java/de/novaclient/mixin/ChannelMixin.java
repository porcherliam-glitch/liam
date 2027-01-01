package de.novaclient.mixin;

import com.mojang.blaze3d.audio.Channel;
import de.novaclient.fx.Bass;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Channel.class)
abstract class ChannelMixin {
	@Shadow
	@Final
	private int source;

	@Inject(method = "play", at = @At("HEAD"))
	private void nova$bass(CallbackInfo info) {
		Bass.apply(source);
	}
}
