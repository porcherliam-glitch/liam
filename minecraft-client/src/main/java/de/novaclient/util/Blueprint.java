package de.novaclient.util;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

import de.novaclient.fx.WorldCanvas;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** Blocks that still have to be placed somewhere, with a preview. */
public final class Blueprint {
	private final Map<BlockPos, Item> blocks = new LinkedHashMap<>();
	private String missing;

	public void clear() {
		blocks.clear();
		missing = null;
	}

	/** @param item null for any block from the hotbar */
	public void add(BlockPos pos, Item item) {
		blocks.put(pos.immutable(), item);
	}

	public int size() {
		return blocks.size();
	}

	/** Name of an item that is needed but not there, or null. */
	public String missing() {
		return missing;
	}

	/** Places up to this many blocks that are in reach. Returns true when everything is done. */
	public boolean build(Minecraft client, int perTick) {
		missing = null;
		int placed = 0;
		for (Iterator<Map.Entry<BlockPos, Item>> iterator = blocks.entrySet().iterator(); iterator.hasNext() && placed < perTick;) {
			Map.Entry<BlockPos, Item> entry = iterator.next();
			BlockPos pos = entry.getKey();
			if (!client.level.getBlockState(pos).canBeReplaced()) {
				iterator.remove();
				continue;
			}
			if (!Miner.inReach(client, pos) || client.player.getBoundingBox().intersects(new AABB(pos))) {
				continue;
			}
			Item item = entry.getValue();
			int slot = item == null ? Hotbar.blocks(client) : Hotbar.find(client, stack -> stack.is(item));
			if (slot < 0 && item != null && Hotbar.canSort(client)) {
				int from = Hotbar.findAnywhere(client, stack -> stack.is(item));
				if (from >= 0) {
					Hotbar.swap(client, from, client.player.getInventory().getSelectedSlot());
					return false;
				}
			}
			if (slot < 0) {
				missing = item == null ? "Blöcke" : new ItemStack(item).getHoverName().getString();
				continue;
			}
			if (Hotbar.place(client, pos, slot)) {
				placed++;
			}
		}
		return blocks.isEmpty();
	}

	/** A block that is still missing and too far away, if nothing else can be done from here. */
	public BlockPos outOfReach(Minecraft client) {
		BlockPos best = null;
		for (BlockPos pos : blocks.keySet()) {
			if (Miner.inReach(client, pos) && !client.player.getBoundingBox().intersects(new AABB(pos))) {
				return null;
			}
			if (best == null || pos.distSqr(client.player.blockPosition()) < best.distSqr(client.player.blockPosition())) {
				best = pos;
			}
		}
		return best;
	}

	public void render(WorldCanvas canvas, int color) {
		int shown = 0;
		for (BlockPos pos : blocks.keySet()) {
			if (canvas.distance(pos.getX(), pos.getY(), pos.getZ()) < 40 && shown++ < 500) {
				canvas.box(new AABB(pos).inflate(-0.06), color, 0.12F, 0.012F);
			}
		}
	}
}
