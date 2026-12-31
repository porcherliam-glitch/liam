package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.util.Targets;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** Outlines creatures through walls, using the game's glowing effect (only you see it). */
public final class EspModule extends Module {
	private final BoolSetting players = bool("players", "Spieler", true);
	private final BoolSetting monsters = bool("monsters", "Monster", true);
	private final BoolSetting animals = bool("animals", "Tiere", false);
	private final ColorSetting playerColor = color("player_color", "Farbe Spieler", 0xFFFF3355, false);
	private final ColorSetting friendColor = color("friend_color", "Farbe Freunde", 0xFF55FF55, false);
	private final ColorSetting monsterColor = color("monster_color", "Farbe Monster", 0xFFFF8833, false);
	private final ColorSetting animalColor = color("animal_color", "Farbe Tiere", 0xFFFFEE55, false);

	public EspModule() {
		super("esp", "ESP", Category.RENDER, "Umrisse von Spielern und Mobs durch Wände.");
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
		ColorSetting color;
		if (entity instanceof Player player) {
			color = Targets.isFriend(player) ? friendColor : playerColor;
		} else {
			color = entity instanceof Enemy ? monsterColor : animalColor;
		}
		return color.argb() & 0xFFFFFF;
	}
}
