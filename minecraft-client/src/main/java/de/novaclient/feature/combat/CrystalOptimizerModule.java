package de.novaclient.feature.combat;

import java.util.HashMap;
import java.util.Map;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;

public final class CrystalOptimizerModule extends Module {
	private final NumberSetting delay = number("delay", "Verschwinden nach (Ticks)", 0, 0, 5, 1);
	private final BoolSetting near = bool("near", "Nachbar-Kristalle auch", false);
	private final Map<EndCrystal, Integer> hit = new HashMap<>();

	public CrystalOptimizerModule() {
		super("crystal_optimizer", "Crystal Optimizer", Category.COMBAT, "Getroffene Endkristalle verschwinden sofort, du kannst schneller neue setzen.");
	}

	public void onAttack(Entity entity) {
		if (!isEnabled() || !(entity instanceof EndCrystal crystal)) {
			return;
		}
		LocalPlayer player = Minecraft.getInstance().player;
		if (player.hasEffect(MobEffects.WEAKNESS) && !player.hasEffect(MobEffects.STRENGTH) && !player.getMainHandItem().has(DataComponents.WEAPON)) {
			// This hit breaks nothing, so the crystal must stay visible.
			return;
		}
		hit.put(crystal, delay.asInt());
		if (near.on()) {
			// One explosion sets off the others.
			for (Entity other : entity.level().getEntities(entity, entity.getBoundingBox().inflate(5), EndCrystal.class::isInstance)) {
				hit.put((EndCrystal) other, delay.asInt() + 1);
			}
		}
	}

	@Override
	public void onTick(Minecraft client) {
		hit.entrySet().removeIf(entry -> {
			if (entry.getValue() > 0) {
				entry.setValue(entry.getValue() - 1);
				return false;
			}
			entry.getKey().discard();
			return true;
		});
	}
}
