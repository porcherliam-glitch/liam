package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class HitSelectModule extends Module {
	private final NumberSetting ticks = number("ticks", "Erlaubt ab Rest-Unverwundbarkeit (Ticks)", 1, 0, 8, 1);
	private final NumberSetting charge = number("charge", "Mindest-Ladung des Schlags (%)", 0, 0, 100, 5);
	private final BoolSetting crit = bool("crit", "Nicht beim Hochspringen zuschlagen", false);
	private final BoolSetting sprint = bool("sprint", "Nur im Sprint zuschlagen (mehr Rückstoß)", false);
	private final BoolSetting players = bool("players", "Nur gegen Spieler", false);

	public HitSelectModule() {
		super("hit_select", "Hit Select", Category.COMBAT, "Lässt nur Schläge durch, die auch Schaden machen.");
	}

	public boolean blocks(Entity target) {
		if (!isEnabled() || !(target instanceof LivingEntity living) || players.on() && !(target instanceof Player)) {
			return false;
		}
		LocalPlayer player = Minecraft.getInstance().player;
		return living.hurtTime > ticks.asInt() || player.getAttackStrengthScale(0.5F) * 100 < charge.get()
				|| sprint.on() && !player.isSprinting() && player.onGround()
				|| crit.on() && !player.onGround() && player.getDeltaMovement().y > 0 && !player.isInWater();
	}
}
