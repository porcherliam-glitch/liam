package de.liamclient.combat;

import de.liamclient.module.Category;
import de.liamclient.module.Module;
import de.liamclient.setting.BoolSetting;
import de.liamclient.util.Targets;
import net.minecraft.world.entity.Entity;

/** A combat module that lets you choose who counts as an opponent. */
abstract class TargetingModule extends Module {
	private final BoolSetting players = bool("players", "Spieler", true);
	private final BoolSetting monsters = bool("monsters", "Monster", true);
	private final BoolSetting animals = bool("animals", "Tiere", false);

	TargetingModule(String id, String name, String description) {
		super(id, name, Category.COMBAT, description);
	}

	protected final boolean isTarget(Entity entity) {
		return Targets.matches(entity, players.on(), monsters.on(), animals.on());
	}
}
