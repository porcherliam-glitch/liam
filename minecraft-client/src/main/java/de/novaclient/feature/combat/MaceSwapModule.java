package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

/** Takes the mace while falling, because it hits harder the deeper you fall. */
public final class MaceSwapModule extends TargetingModule {
	private final NumberSetting height = number("height", "Ab Fallhöhe", 2, 1.5, 20, 0.5);
	private final BoolSetting attack = bool("attack", "Automatisch zuschlagen", true);
	private int back = -1;
	private int wait;

	public MaceSwapModule() {
		super("mace_swap", "Mace", Category.COMBAT, "Nimmt beim Fallen den Streitkolben und schlägt zu.");
	}

	@Override
	public void onTick(Minecraft client) {
		LocalPlayer player = client.player;
		if (back >= 0 && --wait <= 0) {
			player.getInventory().setSelectedSlot(back);
			back = -1;
		}
		if (client.screen != null || player.fallDistance < height.get() || player.onGround() || !(client.hitResult instanceof EntityHitResult hit) || !isTarget(hit.getEntity())) {
			return;
		}
		int slot = Hotbar.find(client, stack -> stack.is(Items.MACE));
		if (slot < 0) {
			return;
		}
		if (back < 0 && player.getInventory().getSelectedSlot() != slot) {
			back = player.getInventory().getSelectedSlot();
		}
		player.getInventory().setSelectedSlot(slot);
		wait = 5;
		if (attack.on()) {
			Targets.attack(client, hit.getEntity());
		}
	}
}
