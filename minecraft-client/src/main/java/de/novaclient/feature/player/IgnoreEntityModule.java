package de.novaclient.feature.player;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.util.Targets;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;

/** The crosshair goes through things that are in the way. The mixin of the player asks this module. */
public final class IgnoreEntityModule extends Module {
	private final BoolSetting stands = bool("stands", "Rüstungsständer", true);
	private final BoolSetting frames = bool("frames", "Rahmen und Bilder", true);
	private final BoolSetting vehicles = bool("vehicles", "Boote und Loren", true);
	private final BoolSetting pets = bool("pets", "Gezähmte Tiere", true);
	private final BoolSetting friends = bool("friends", "Freunde", false);

	public IgnoreEntityModule() {
		super("ignore_entity", "IgnoreEntity", Category.PLAYER, "Klicke durch Rüstungsständer, Rahmen, Boote oder Haustiere hindurch.");
	}

	public boolean ignores(Entity entity) {
		return isEnabled() && (stands.on() && entity instanceof ArmorStand || frames.on() && entity instanceof HangingEntity
				|| vehicles.on() && (entity instanceof AbstractBoat || entity instanceof AbstractMinecart) || pets.on() && entity instanceof TamableAnimal animal && animal.isTame()
				|| friends.on() && entity instanceof Player player && Targets.isFriend(player));
	}
}
