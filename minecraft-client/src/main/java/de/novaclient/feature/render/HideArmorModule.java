package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

public final class HideArmorModule extends Module {
	private final BoolSetting self = bool("self", "Bei dir", true);
	private final BoolSetting others = bool("others", "Bei anderen", false);
	private final BoolSetting friends = bool("friends", "Nur bei Freunden (statt bei allen anderen)", false);
	private final BoolSetting head = bool("head", "Helm", true);
	private final BoolSetting chest = bool("chest", "Brustplatte", true);
	private final BoolSetting legs = bool("legs", "Hose", true);
	private final BoolSetting feet = bool("feet", "Schuhe", true);

	public HideArmorModule() {
		super("hide_armor", "Hide Armour", Category.RENDER, "Blendet Rüstung aus, damit man den Skin sieht. Jedes Teil einzeln wählbar.");
		friends.showIf(others::on);
	}

	public boolean hides(int playerId) {
		Minecraft client = Minecraft.getInstance();
		if (!isEnabled() || client.player == null) {
			return false;
		}
		if (playerId == client.player.getId()) {
			return self.on();
		}
		return others.on() && (!friends.on() || client.level.getEntity(playerId) instanceof Player player && Targets.isFriend(player));
	}

	/** True if this piece is not to be seen. */
	public boolean hides(int playerId, EquipmentSlot slot) {
		return hides(playerId) && switch (slot) {
			case HEAD -> head.on();
			case CHEST -> chest.on();
			case LEGS -> legs.on();
			case FEET -> feet.on();
			default -> false;
		};
	}
}
