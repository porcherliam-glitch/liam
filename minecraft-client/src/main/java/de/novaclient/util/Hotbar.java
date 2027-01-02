package de.novaclient.util;

import java.util.function.Predicate;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Doing something with an item of the hotbar and putting everything back afterwards. */
public final class Hotbar {
	private Hotbar() {
	}

	/** First hotbar slot with a fitting item, or -1. */
	public static int find(Minecraft client, Predicate<ItemStack> fits) {
		return Items.bestHotbarSlot(client, stack -> !stack.isEmpty() && fits.test(stack) ? 1 : 0);
	}

	public static int count(Minecraft client, Item item) {
		int count = 0;
		Inventory inventory = client.player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			if (inventory.getItem(slot).is(item)) {
				count += inventory.getItem(slot).getCount();
			}
		}
		return count;
	}

	/** True while the inventory can be clicked: no chest is open and nothing hangs on the mouse. */
	public static boolean canSort(Minecraft client) {
		return Items.canUseInventory(client);
	}

	public static void click(Minecraft client, int menuSlot, int button, ClickType type) {
		Items.click(client, menuSlot, button, type);
	}

	public static int menuSlot(int inventoryIndex) {
		return Items.menuSlot(inventoryIndex);
	}

	/** Exchanges an inventory slot (0-35) with a hotbar slot. */
	public static void swap(Minecraft client, int from, int hotbarSlot) {
		Items.click(client, Items.menuSlot(from), hotbarSlot, ClickType.SWAP);
	}

	/** First slot of the whole inventory with a fitting item, or -1. */
	public static int findAnywhere(Minecraft client, Predicate<ItemStack> fits) {
		for (int slot = 0; slot < 36; slot++) {
			ItemStack stack = client.player.getInventory().getItem(slot);
			if (!stack.isEmpty() && fits.test(stack)) {
				return slot;
			}
		}
		return -1;
	}

	public static void select(Minecraft client, int slot) {
		client.player.getInventory().setSelectedSlot(slot);
	}

	/** Runs the action with this slot selected. */
	public static void with(Minecraft client, int slot, Runnable action) {
		Inventory inventory = client.player.getInventory();
		int previous = inventory.getSelectedSlot();
		inventory.setSelectedSlot(slot);
		action.run();
		inventory.setSelectedSlot(previous);
	}

	/** Uses the item in the hand while looking somewhere else for a moment. */
	public static void useLooking(Minecraft client, int slot, float yaw, float pitch) {
		LocalPlayer player = client.player;
		float oldYaw = player.getYRot();
		float oldPitch = player.getXRot();
		player.setYRot(yaw);
		player.setXRot(pitch);
		with(client, slot, () -> {
			client.gameMode.useItem(player, InteractionHand.MAIN_HAND);
			player.swing(InteractionHand.MAIN_HAND);
		});
		player.setYRot(oldYaw);
		player.setXRot(oldPitch);
	}

	/** Full blocks that do not fall down. */
	public static int blocks(Minecraft client) {
		return Items.bestHotbarSlot(client, stack -> stack.getItem() instanceof BlockItem item && !(item.getBlock() instanceof FallingBlock)
				&& item.getBlock().defaultBlockState().isCollisionShapeFullBlock(client.level, client.player.blockPosition()) ? stack.getCount() : 0);
	}

	/** Places a block against one of its neighbors. Returns false if there is nothing to place it against. */
	public static boolean place(Minecraft client, BlockPos pos, int slot) {
		if (slot < 0 || !client.level.getBlockState(pos).canBeReplaced()) {
			return false;
		}
		for (Direction direction : Direction.values()) {
			BlockPos neighbour = pos.relative(direction);
			if (client.level.getBlockState(neighbour).canBeReplaced() || Work.reacts(client.level.getBlockState(neighbour))) {
				continue;
			}
			Direction face = direction.getOpposite();
			Vec3 point = Vec3.atCenterOf(neighbour).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
			if (client.player.getEyePosition().distanceTo(point) > 5) {
				continue;
			}
			with(client, slot, () -> {
				client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, new BlockHitResult(point, face, neighbour, false));
				client.player.swing(InteractionHand.MAIN_HAND);
			});
			return true;
		}
		return false;
	}

	/** Clicks on a block with the item of a slot. */
	public static void useOn(Minecraft client, BlockPos pos, Direction face, int slot) {
		Vec3 point = Vec3.atCenterOf(pos).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
		with(client, slot, () -> {
			client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, new BlockHitResult(point, face, pos, false));
			client.player.swing(InteractionHand.MAIN_HAND);
		});
	}

	/** How many of these things are in the whole inventory. */
	public static int countAll(Minecraft client, Item item) {
		int count = 0;
		for (ItemStack stack : client.player.getInventory()) {
			count += stack.is(item) ? stack.getCount() : 0;
		}
		return count;
	}
}
