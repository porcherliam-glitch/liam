package de.novaclient.feature.world;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Hides everything but ores. Several mixins read {@link #active}. */
public final class XRayModule extends Module {
	/** Read very often and from the chunk building threads, so it is a plain static flag. */
	public static volatile boolean active;

	public XRayModule() {
		super("xray", "XRay", Category.WORLD, "Zeigt nur noch Erze durch die Wände.");
	}

	@Override
	public boolean remembersState() {
		return false;
	}

	@Override
	protected void onEnable(Minecraft client) {
		active = true;
		rebuild(client);
	}

	@Override
	protected void onDisable(Minecraft client) {
		active = false;
		rebuild(client);
	}

	private static void rebuild(Minecraft client) {
		if (client.level != null) {
			client.levelRenderer.allChanged();
		}
	}

	public static boolean isVisible(BlockState state) {
		return state.is(BlockTags.COAL_ORES) || state.is(BlockTags.IRON_ORES) || state.is(BlockTags.COPPER_ORES)
				|| state.is(BlockTags.GOLD_ORES) || state.is(BlockTags.REDSTONE_ORES) || state.is(BlockTags.LAPIS_ORES)
				|| state.is(BlockTags.EMERALD_ORES) || state.is(BlockTags.DIAMOND_ORES) || state.is(Blocks.NETHER_QUARTZ_ORE)
				|| state.is(Blocks.ANCIENT_DEBRIS) || state.is(Blocks.SPAWNER);
	}
}
