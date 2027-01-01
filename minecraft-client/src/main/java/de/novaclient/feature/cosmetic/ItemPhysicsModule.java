package de.novaclient.feature.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;

/** Dropped items tumble through the air and lie flat on the ground. */
public final class ItemPhysicsModule extends Module {
	/** Remembers what the state of the game does not know. Implemented by a mixin. */
	public interface Falling {
		void nova$set(float airTime, int seed);

		float nova$airTime();

		int nova$seed();
	}

	public ItemPhysicsModule() {
		super("item_physics", "Item Physic", Category.COSMETICS, "Liegende Gegenstände fallen echt und liegen flach am Boden.");
	}

	public void remember(ItemEntity item, Falling state, float partialTick) {
		state.nova$set(item.onGround() || item.isInWater() ? 0 : item.tickCount + partialTick, item.getId());
	}

	/** @param height of the lying item, in blocks */
	public void apply(PoseStack pose, Falling state, boolean flat) {
		float air = state.nova$airTime();
		int seed = state.nova$seed();
		pose.translate(0, flat ? 0.035F : 0.125F, 0);
		pose.mulPose(Axis.YP.rotationDegrees(seed * 137 % 360));
		if (flat) {
			pose.mulPose(Axis.XP.rotationDegrees(90));
		}
		if (air > 0) {
			pose.mulPose(Axis.XP.rotation(Mth.wrapDegrees(air * 14 + seed) * Mth.DEG_TO_RAD));
			pose.mulPose(Axis.ZP.rotation(Mth.wrapDegrees(air * 9) * Mth.DEG_TO_RAD));
		}
	}
}
