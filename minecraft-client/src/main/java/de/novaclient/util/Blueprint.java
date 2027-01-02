package de.novaclient.util;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import de.novaclient.fx.WorldCanvas;
import de.novaclient.ui.anim.AnimationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.FallingBlock;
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

	/** Takes away what is already there. */
	public void tidy(Minecraft client) {
		blocks.keySet().removeIf(pos -> !client.level.getBlockState(pos).canBeReplaced());
	}

	/** The block to place next from here: reachable, with something to hold on to, the nearest and lowest first. */
	public BlockPos next(Minecraft client) {
		BlockPos best = null;
		double bestValue = Double.MAX_VALUE;
		for (BlockPos pos : blocks.keySet()) {
			if (!Miner.inReach(client, pos) || client.player.getBoundingBox().intersects(new AABB(pos)) || Work.support(client, pos) == null) {
				continue;
			}
			double value = pos.distSqr(client.player.blockPosition()) + pos.getY() * 4;
			if (value < bestValue) {
				bestValue = value;
				best = pos;
			}
		}
		return best;
	}

	/** Hotbar slot with the item for a place, or -1. Gets it from the inventory if necessary. */
	public int slotFor(Minecraft client, BlockPos pos) {
		missing = null;
		Item item = blocks.get(pos);
		int slot = item == null ? Hotbar.blocks(client) : Hotbar.find(client, stack -> stack.is(item));
		if (slot < 0 && Hotbar.canSort(client)) {
			int from = Hotbar.findAnywhere(client, stack -> item == null ? stack.getItem() instanceof BlockItem block && !(block.getBlock() instanceof FallingBlock)
					&& block.getBlock().defaultBlockState().isCollisionShapeFullBlock(client.level, pos) : stack.is(item));
			if (from >= 0) {
				Hotbar.swap(client, from, client.player.getInventory().getSelectedSlot());
				return client.player.getInventory().getSelectedSlot();
			}
		}
		if (slot < 0) {
			missing = item == null ? "Blöcke" : new ItemStack(item).getHoverName().getString();
		}
		return slot;
	}

	/** Any block that is still missing, the nearest first. */
	public BlockPos nearest(Minecraft client, Set<BlockPos> except) {
		BlockPos best = null;
		for (BlockPos pos : blocks.keySet()) {
			if (except.contains(pos)) {
				continue;
			}
			if (best == null || pos.distSqr(client.player.blockPosition()) < best.distSqr(client.player.blockPosition())) {
				best = pos;
			}
		}
		return best;
	}

	public void remove(BlockPos pos) {
		blocks.remove(pos);
	}

	public void render(WorldCanvas canvas, int color) {
		int shown = 0;
		for (BlockPos pos : blocks.keySet()) {
			if (canvas.distance(pos.getX(), pos.getY(), pos.getZ()) < 40 && shown++ < 500) {
				// A wave of light runs from you through everything that is still missing
				float wave = Math.max(0, Mth.sin(AnimationManager.time() * 2.4F - (float) canvas.distance(pos.getX(), pos.getY(), pos.getZ()) * 0.6F));
				canvas.box(new AABB(pos).inflate(-0.06), color, 0.07F + 0.13F * wave, 0.008F + 0.008F * wave);
			}
		}
	}
}
