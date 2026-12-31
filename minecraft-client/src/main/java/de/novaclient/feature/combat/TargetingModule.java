package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.util.Targets;
import net.minecraft.world.entity.Entity;

/** A combat module that lets you choose who counts as an opponent. */
public abstract class TargetingModule extends Module {
	private final BoolSetting players = bool("players", "Spieler", true);
	private final BoolSetting monsters = bool("monsters", "Monster", true);
	private final BoolSetting animals = bool("animals", "Tiere", false);

	protected TargetingModule(String id, String name, Category category, String description) {
		super(id, name, category, description);
	}

	protected final boolean isTarget(Entity entity) {
		return Targets.matches(entity, players.on(), monsters.on(), animals.on());
	}
}
