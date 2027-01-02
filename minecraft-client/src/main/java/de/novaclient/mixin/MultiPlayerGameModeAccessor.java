package de.novaclient.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MultiPlayerGameMode.class)
public interface MultiPlayerGameModeAccessor {
	@Accessor("destroyDelay")
	void nova$setDestroyDelay(int ticks);

	@Accessor("destroyDelay")
	int nova$destroyDelay();

	@Accessor("destroyProgress")
	float nova$destroyProgress();
}
