package de.novaclient.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
	@Accessor("noJumpDelay")
	void nova$setNoJumpDelay(int ticks);

	@Accessor("noJumpDelay")
	int nova$noJumpDelay();
}
