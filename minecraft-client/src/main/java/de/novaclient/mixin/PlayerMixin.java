package de.novaclient.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.novaclient.Modules;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
abstract class PlayerMixin {
	/** Scaffold: nobody falls off the edge. */
	@ModifyReturnValue(method = "isStayingOnGroundSurface", at = @At("RETURN"))
	private boolean nova$holdEdge(boolean staying) {
		return staying || (Object) this instanceof LocalPlayer && Modules.SCAFFOLD.holdsEdge();
	}

	@ModifyReturnValue(method = "getBlockSpeedFactor", at = @At("RETURN"))
	private float nova$fastOnSoulSand(float factor) {
		return (Object) this instanceof LocalPlayer ? Modules.NO_SLOW.onBlock(factor) : factor;
	}

	@ModifyReturnValue(method = "entityInteractionRange", at = @At("RETURN"))
	private double nova$attackRange(double range) {
		return (Object) this instanceof LocalPlayer ? range + Modules.REACH.attack() : range;
	}

	@ModifyReturnValue(method = "blockInteractionRange", at = @At("RETURN"))
	private double nova$blockRange(double range) {
		return (Object) this instanceof LocalPlayer ? range + Modules.REACH.blocks() : range;
	}

	@ModifyReturnValue(method = "isPushedByFluid", at = @At("RETURN"))
	private boolean nova$againstTheCurrent(boolean pushed) {
		return pushed && !((Object) this instanceof LocalPlayer && Modules.ANTI_KNOCKBACK.ignoresCurrents());
	}
}
