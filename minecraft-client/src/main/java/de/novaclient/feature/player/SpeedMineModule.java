package de.novaclient.feature.player;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.NumberSetting;
import net.minecraft.world.level.block.Blocks;

/** Blocks break a little earlier. The mixin of the game mode asks for the share. */
public final class SpeedMineModule extends Module {
	private final NumberSetting share = number("share", "Fertig bei (%)", 75, 70, 99, 1);

	public SpeedMineModule() {
		super("speed_mine", "Speed Mine", Category.PLAYER, "Baut Blöcke schneller ab (bis 30 %).");
	}

	public float share() {
		return isEnabled() ? share.asFloat() / 100 : 1;
	}
}
