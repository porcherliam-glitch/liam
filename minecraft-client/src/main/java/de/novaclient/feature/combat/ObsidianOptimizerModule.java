package de.novaclient.feature.combat;

import java.util.function.Predicate;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

public final class ObsidianOptimizerModule extends Module {
	private final NumberSetting delay = number("delay", "Pause vor dem Wechsel (Ticks)", 0, 0, 10, 1);
	private final BoolSetting back = bool("back", "Nach dem Kristall wieder Obsidian", false);
	private final BoolSetting anchors = bool("anchors", "Auch Seelenanker: danach Glowstone, dann zünden", true);
	private int obsidian;
	private ItemStack last = ItemStack.EMPTY;
	private Predicate<ItemStack> next;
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
		if (anchors.on() && !last.isEmpty() && (stack.isEmpty() || stack.is(last.getItem())) && stack.getCount() == last.getCount() - 1) {
			if (last.is(Items.RESPAWN_ANCHOR)) {
				next = other -> other.is(Items.GLOWSTONE);
				wait = delay.asInt();
			} else if (last.is(Items.GLOWSTONE) && client.hitResult instanceof BlockHitResult hit && client.level.getBlockState(hit.getBlockPos()).is(Blocks.RESPAWN_ANCHOR)) {
				// Anything that cannot be placed sets it off.
				next = other -> !(other.getItem() instanceof BlockItem) && !other.is(Items.END_CRYSTAL);
				wait = delay.asInt();
			}
		}
		last = stack.copy();
		obsidian = obsidianNow;
		crystals = crystalsNow;
		if (wait >= 0 && wait-- == 0) {
			Predicate<ItemStack> wanted = next != null ? next : other -> other.is(toObsidian ? Items.OBSIDIAN : Items.END_CRYSTAL);
			next = null;
			int slot = Hotbar.find(client, wanted);
			if (slot >= 0) {
				Hotbar.select(client, slot);
				last = client.player.getMainHandItem().copy();
			}
			obsidian = 0;
			crystals = 0;
		}
	}
}
