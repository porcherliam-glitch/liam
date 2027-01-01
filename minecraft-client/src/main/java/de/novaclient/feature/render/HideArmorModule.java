package de.novaclient.feature.render;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import net.minecraft.client.Minecraft;

public final class HideArmorModule extends Module {
	private final BoolSetting self = bool("self", "Bei dir", true);
	private final BoolSetting others = bool("others", "Bei anderen", false);

	public HideArmorModule() {
		super("hide_armor", "Hide Armour", Category.RENDER, "Blendet Rüstung aus, damit man den Skin sieht.");
	}

	public boolean hides(int playerId) {
		Minecraft client = Minecraft.getInstance();
		return isEnabled() && (client.player != null && playerId == client.player.getId() ? self : others).on();
	}
}
