package de.novaclient.feature.cosmetic;

import de.novaclient.fx.Foliage;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Plants move in the wind. Strength and speed travel to the terrain shader inside the light of every vertex. */
public final class WavingFoliageModule extends Module {
	private static final int[] STRENGTHS = {1, 2, 3, 5, 7};
	private final ModeSetting strength = mode("strength", "Wind", "Ganz sanft", "Leicht", "Normal", "Windig", "Sturm");
	private final ModeSetting speed = mode("speed", "Tempo", "Langsam", "Normal", "Schnell", "Wild");
	private final BoolSetting leaves = bool("leaves", "Blätter an Bäumen", true);
	private final BoolSetting plants = bool("plants", "Gras, Blumen und Felder", true);
	private int shown = -1;

	public WavingFoliageModule() {
		super("waving_foliage", "Waving Foliage", Category.COSMETICS, "Blätter, Gras und Blumen bewegen sich im Wind, vom sanften Hauch bis zum Sturm.");
		strength.set("Normal");
		speed.set("Normal");
	}

	public boolean moves(BlockState state) {
		return isEnabled() && Foliage.isPlant(state) && (state.getBlock() instanceof LeavesBlock ? leaves : plants).on();
	}

	/** Three bits for the strength, two for the speed; see terrain.vsh. */
	public int mark() {
		return STRENGTHS[strength.index()] << 8 | speed.index() << 11;
	}

	private int choice() {
		return mark() | (leaves.on() ? 1 : 0) | (plants.on() ? 2 : 0);
	}

	@Override
	public void onTick(Minecraft client) {
		if (shown != choice()) {
			shown = choice();
			client.levelRenderer.allChanged();
		}
	}

	@Override
	protected void onEnable(Minecraft client) {
		shown = -1;
	}

	@Override
	protected void onDisable(Minecraft client) {
		if (client.level != null) {
			client.levelRenderer.allChanged();
		}
	}
}
