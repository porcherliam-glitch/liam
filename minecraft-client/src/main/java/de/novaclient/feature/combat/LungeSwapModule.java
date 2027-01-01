package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.OneShotModule;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;

/** Dashes forward with a spear and takes the old weapon again. */
public final class LungeSwapModule extends OneShotModule {
	private int back;
	private boolean thrust;

	public LungeSwapModule() {
		super("lunge_swap", "Lunge Swap", Category.COMBAT, "Eigene Taste: springt mit dem Speer nach vorne und wechselt zurück.");
	}

	@Override
	protected boolean step(Minecraft client, int step) {
		if (step == 0) {
			int slot = Hotbar.find(client, stack -> stack.is(ItemTags.SPEARS));
			if (slot < 0) {
				return fail("Kein Speer in der Hotbar");
			}
			thrust = false;
			back = client.player.getInventory().getSelectedSlot();
			Hotbar.select(client, slot);
			return true;
		}
		if (step < 60 && client.player.cannotAttackWithItem(client.player.getMainHandItem(), 0)) {
			// The spear must be fully charged first.
			return true;
		}
		if (!thrust) {
			thrust = true;
			var weapon = client.player.getMainHandItem().get(DataComponents.PIERCING_WEAPON);
			if (weapon != null) {
				client.gameMode.piercingAttack(weapon);
				client.player.swing(InteractionHand.MAIN_HAND);
			}
			pause(2);
			return true;
		}
		Hotbar.select(client, back);
		return false;
	}
}
