package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;

/** The mixin of the player adds the distance. */
public final class ReachModule extends Module {
	private final NumberSetting attack = number("attack", "Angriff weiter um", 0.5, 0, 3, 0.1);
	private final NumberSetting blocks = number("blocks", "Blöcke weiter um", 0.5, 0, 3, 0.1);

	private final BoolSetting weapon = bool("weapon", "Angriff nur mit Waffe", false);
	private final BoolSetting moving = bool("moving", "Angriff nur beim Sprinten", false);

	public ReachModule() {
		super("reach", "Reach", Category.COMBAT, "Du triffst Gegner und Blöcke aus größerer Entfernung.");
	}

	public double attack() {
		LocalPlayer player = Minecraft.getInstance().player;
		boolean allowed = isEnabled() && player != null && (!weapon.on() || player.getMainHandItem().has(DataComponents.WEAPON)) && (!moving.on() || player.isSprinting());
		return allowed ? attack.get() : 0;
	}

	public double blocks() {
		return isEnabled() ? blocks.get() : 0;
	}
}
