package de.liamclient.visual;

import de.liamclient.module.Category;
import de.liamclient.module.Module;
import de.liamclient.setting.BoolSetting;
import de.liamclient.util.Targets;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** Outlines creatures through walls, using the game's glowing effect (only you see it). */
public final class EspModule extends Module {
	private final BoolSetting players = bool("players", "Spieler", true);
	private final BoolSetting monsters = bool("monsters", "Monster", true);
	private final BoolSetting animals = bool("animals", "Tiere", false);

	public EspModule() {
		super("esp", "ESP", Category.VISUAL, "Umrisse von Spielern und Mobs durch Wände.");
	}

	public boolean shows(Entity entity) {
		if (!isEnabled() || !(entity instanceof LivingEntity)) {
			return false;
		}
		// Friends are shown too, just in another color.
		if (entity instanceof Player player && Targets.isFriend(player)) {
			return players.on();
		}
		return Targets.matches(entity, players.on(), monsters.on(), animals.on());
	}

	/** Outline color without alpha. */
	public int color(Entity entity) {
		if (entity instanceof Player player) {
			return Targets.isFriend(player) ? 0x55FF55 : 0xFF3355;
		}
		return entity instanceof Enemy ? 0xFF8833 : 0xFFEE55;
	}
}
