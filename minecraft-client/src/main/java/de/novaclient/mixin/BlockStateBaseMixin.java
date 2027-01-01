package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.novaclient.Modules;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class BlockStateBaseMixin {
	// The same number everywhere: blocks are no longer turned at random.
	@ModifyReturnValue(method = "getSeed", at = @At("RETURN"))
	private long nova$noRotation(long seed) {
		return Modules.NO_BLOCK_ROTATION.isEnabled() ? 0 : seed;
	}
}
