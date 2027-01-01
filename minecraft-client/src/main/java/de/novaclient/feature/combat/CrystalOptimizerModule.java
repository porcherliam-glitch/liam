package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;

/** Removes a crystal on your side right after the hit, instead of waiting for the server. */
public final class CrystalOptimizerModule extends Module {
	private EndCrystal hit;

	public CrystalOptimizerModule() {
		super("crystal_optimizer", "Crystal Optimizer", Category.COMBAT, "Getroffene Endkristalle verschwinden sofort, du kannst schneller neue setzen.");
	}

	public void onAttack(Entity entity) {
		if (isEnabled() && entity instanceof EndCrystal crystal) {
			hit = crystal;
		}
	}

	@Override
	public void onTick(Minecraft client) {
		if (hit != null) {
			hit.discard();
			hit = null;
		}
	}
}
