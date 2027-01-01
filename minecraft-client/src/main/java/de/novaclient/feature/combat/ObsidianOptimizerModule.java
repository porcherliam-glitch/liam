package de.novaclient.feature.combat;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ObsidianOptimizerModule extends Module {
	private final NumberSetting delay = number("delay", "Pause vor dem Wechsel (Ticks)", 0, 0, 10, 1);
	private final BoolSetting back = bool("back", "Nach dem Kristall wieder Obsidian", false);
	private int obsidian;
	private int crystals;
	private int wait = -1;
	private boolean toObsidian;

	public ObsidianOptimizerModule() {
		super("obsidian_optimizer", "Obsidian Optimizer", Category.COMBAT, "Nimmt sofort die Kristalle, wenn du Obsidian gesetzt hast.");
	}

	@Override
	public void onTick(Minecraft client) {
		ItemStack stack = client.player.getMainHandItem();
		int obsidianNow = stack.is(Items.OBSIDIAN) ? stack.getCount() : 0;
		int crystalsNow = stack.is(Items.END_CRYSTAL) ? stack.getCount() : 0;
		if (obsidian > 0 && obsidianNow == obsidian - 1 && (obsidianNow > 0 || stack.isEmpty())) {
			wait = delay.asInt();
			toObsidian = false;
		} else if (back.on() && crystals > 0 && crystalsNow == crystals - 1 && crystalsNow > 0) {
			wait = delay.asInt();
			toObsidian = true;
		}
		obsidian = obsidianNow;
		crystals = crystalsNow;
		if (wait >= 0 && wait-- == 0) {
			int slot = Hotbar.find(client, other -> other.is(toObsidian ? Items.OBSIDIAN : Items.END_CRYSTAL));
			if (slot >= 0) {
				Hotbar.select(client, slot);
			}
			obsidian = 0;
			crystals = 0;
		}
	}
}
