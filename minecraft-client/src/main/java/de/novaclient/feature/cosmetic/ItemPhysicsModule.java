package de.novaclient.feature.cosmetic;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;

/** Dropped items tumble through the air and lie flat on the ground. */
public final class ItemPhysicsModule extends Module {
	/** Remembers what the state of the game does not know. Implemented by a mixin. */
	public interface Falling {
		void nova$set(float airTime, float groundTime, int seed);

		float nova$groundTime();

		float nova$airTime();

		int nova$seed();
	}

	private final NumberSetting spin = number("spin", "Drehen in der Luft (%)", 100, 0, 300, 10);
	private final BoolSetting lie = bool("lie", "Flach hinlegen", true);
	private final BoolSetting hop = bool("hop", "Hüpfen beim Aufkommen", true);
	private final NumberSetting size = number("size", "Größe (%)", 100, 50, 250, 10);
	private final BoolSetting swim = bool("swim", "Im Wasser schaukeln", true);
	private final Map<Integer, Integer> landed = new HashMap<>();

	public ItemPhysicsModule() {
		super("item_physics", "Item Physic", Category.COSMETICS, "Gegenstände fallen echt, hüpfen beim Aufkommen, liegen flach am Boden und schaukeln im Wasser.");
	}

	public void remember(ItemEntity item, Falling state, float partialTick) {
		boolean lies = item.onGround() || item.isInWater();
		if (landed.size() > 500) {
			landed.clear();
		}
		// Only things that were seen in the air jump when they land.
		int since = landed.merge(item.getId(), lies ? item.tickCount - 100 : Integer.MIN_VALUE, (old, now) -> !lies ? Integer.MIN_VALUE : old == Integer.MIN_VALUE ? item.tickCount : old);
		float ground = lies ? item.tickCount - since + partialTick : 0;
		state.nova$set(lies ? 0 : item.tickCount + partialTick, item.isInWater() ? -1 - ground : ground, item.getId());
	}

	/** @param height of the lying item, in blocks */
	public void apply(PoseStack pose, Falling state, boolean flat) {
		float air = state.nova$airTime();
		int seed = state.nova$seed();
		float ground = state.nova$groundTime();
		if (hop.on() && ground > 0 && ground < 14) {
			// Two small jumps, the second one lower
			float first = ground < 8 ? Mth.sin(ground / 8 * Mth.PI) * 0.20F : Mth.sin((ground - 8) / 6 * Mth.PI) * 0.07F;
			pose.translate(0, first, 0);
		}
		if (swim.on() && ground < 0) {
			float time = -ground * 0.09F + seed;
			pose.translate(0, 0.05F + 0.04F * Mth.sin(time), 0);
			pose.mulPose(Axis.ZP.rotation(0.16F * Mth.sin(time * 0.8F)));
			pose.mulPose(Axis.XP.rotation(0.13F * Mth.cos(time * 0.7F)));
		}
		float big = size.asFloat() / 100;
		pose.scale(big, big, big);
		pose.translate(0, flat && lie.on() ? 0.035F : flat ? 0.25F : 0.125F, 0);
		pose.mulPose(Axis.YP.rotationDegrees(seed * 137 % 360));
		if (flat && lie.on()) {
			pose.mulPose(Axis.XP.rotationDegrees(90));
		}
		air *= spin.asFloat() / 100;
		if (air > 0) {
			pose.mulPose(Axis.XP.rotation(Mth.wrapDegrees(air * 14 + seed) * Mth.DEG_TO_RAD));
			pose.mulPose(Axis.ZP.rotation(Mth.wrapDegrees(air * 9) * Mth.DEG_TO_RAD));
		}
	}
}
