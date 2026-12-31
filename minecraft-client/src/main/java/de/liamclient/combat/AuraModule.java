package de.liamclient.combat;

import de.liamclient.setting.BoolSetting;
import de.liamclient.setting.NumberSetting;
import de.liamclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;

public final class AuraModule extends TargetingModule {
	private final NumberSetting range = number("range", "Reichweite", 3.0, 2.0, 4.5, 0.1);
	private final BoolSetting turn = bool("turn", "Zum Ziel drehen", true);
	private final BoolSetting onlyWeapon = bool("only_weapon", "Nur mit Waffe", false);
	private final BoolSetting throughWalls = bool("through_walls", "Durch Wände", false);

	public AuraModule() {
		super("aura", "Aura", "Greift Gegner in deiner Nähe von selbst an.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null || client.player.isUsingItem() || client.player.isSpectator()
				|| onlyWeapon.on() && !client.player.getMainHandItem().has(DataComponents.WEAPON)) {
			return;
		}
		LivingEntity target = Targets.nearest(client, range.get(), throughWalls.on(), this::isTarget);
		if (target == null) {
			return;
		}
		if (turn.on()) {
			float[] rotation = Targets.rotationTo(client.player, target);
			client.player.setYRot(rotation[0]);
			client.player.setXRot(rotation[1]);
		}
		if (Targets.ready(client)) {
			Targets.attack(client, target);
		}
	}
}
