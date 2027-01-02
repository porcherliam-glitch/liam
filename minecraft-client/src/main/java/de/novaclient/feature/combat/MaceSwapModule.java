package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Rotations;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.EntityHitResult;

/** Takes the mace while falling, because it hits harder the deeper you fall. */
public final class MaceSwapModule extends TargetingModule {
	private final NumberSetting height = number("height", "Ab Fallhöhe", 2, 1.5, 20, 0.5);
	private final BoolSetting attack = bool("attack", "Automatisch zuschlagen", true);
	private final BoolSetting near = bool("near", "Auch ohne genau zu zielen", false);
	private final NumberSetting range = number("range", "Reichweite dabei", 3, 2, 4.5, 0.1);
	private int back = -1;
	private int wait;

	public MaceSwapModule() {
		super("mace_swap", "Mace", Category.COMBAT, "Nimmt beim Fallen den Streitkolben und schlägt zu.");
		range.showIf(near::on);
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (back >= 0 && --wait <= 0) {
			player.getInventory().setSelectedSlot(back);
			back = -1;
		}
		if (client.screen != null || player.fallDistance < height.get() || player.onGround()) {
			return;
		}
		Entity target = client.hitResult instanceof EntityHitResult hit && isTarget(hit.getEntity()) ? hit.getEntity() : near.on() ? pick(client, range.get(), false) : null;
		if (target == null) {
			return;
		}
		int slot = best(client, target);
		if (slot < 0) {
			return;
		}
		if (back < 0 && player.getInventory().getSelectedSlot() != slot) {
			back = player.getInventory().getSelectedSlot();
		}
		player.getInventory().setSelectedSlot(slot);
		wait = 5;
		if (attack.on()) {
			float[] rotation = Targets.rotationTo(player, target);
			Rotations.send(player, rotation[0], rotation[1]);
			Targets.attack(client, target);
		}
	}

	/** With several maces: density for deep falls, breach against strong armor. */
	private static int best(Minecraft client, Entity target) {
		double fall = client.player.fallDistance;
		double armor = target instanceof LivingEntity living ? living.getArmorValue() : 0;
		return de.novaclient.util.Items.bestHotbarSlot(client, stack -> {
			if (!stack.is(Items.MACE)) {
				return 0;
			}
			double value = 1;
			for (var entry : stack.getEnchantments().entrySet()) {
				value += entry.getKey().is(Enchantments.DENSITY) ? entry.getIntValue() * 0.5 * fall : entry.getKey().is(Enchantments.BREACH) ? entry.getIntValue() * armor * 0.25 : 0;
			}
			return value;
		});
	}
}
