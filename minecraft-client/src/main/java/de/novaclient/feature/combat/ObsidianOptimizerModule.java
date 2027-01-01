package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** After obsidian follows a crystal: changes to it by itself. */
public final class ObsidianOptimizerModule extends Module {
	private int before;

	public ObsidianOptimizerModule() {
		super("obsidian_optimizer", "Obsidian Optimizer", Category.COMBAT, "Nimmt sofort die Kristalle, wenn du Obsidian gesetzt hast.");
	}

	@Override
	public void onTick(Minecraft client) {
		ItemStack stack = client.player.getMainHandItem();
		int now = stack.is(Items.OBSIDIAN) ? stack.getCount() : 0;
		if (now > 0 && before == now + 1 || now == 0 && before == 1 && stack.isEmpty()) {
			int slot = Hotbar.find(client, crystal -> crystal.is(Items.END_CRYSTAL));
			if (slot >= 0) {
				Hotbar.select(client, slot);
			}
			now = 0;
		}
		before = now;
	}
}
