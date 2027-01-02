package de.novaclient.mixin;

import de.novaclient.feature.cosmetic.ItemPhysicsModule;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemEntityRenderState.class)
abstract class ItemEntityRenderStateMixin implements ItemPhysicsModule.Falling {
	@Unique
	private float nova$airTime;
	@Unique
	private float nova$groundTime;
	@Unique
	private int nova$seed;

	@Override
	public void nova$set(float airTime, float groundTime, int seed) {
		nova$groundTime = groundTime;
		nova$airTime = airTime;
		nova$seed = seed;
	}

	@Override
	public float nova$airTime() {
		return nova$airTime;
	}

	@Override
	public int nova$seed() {
		return nova$seed;
	}

	@Override
	public float nova$groundTime() {
		return nova$groundTime;
	}
}
