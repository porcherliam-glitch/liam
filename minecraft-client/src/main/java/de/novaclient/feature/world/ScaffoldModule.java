package de.novaclient.feature.world;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.util.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class ScaffoldModule extends Module {
	public ScaffoldModule() {
		super("scaffold", "Scaffold", Category.WORLD, "Setzt beim Laufen Blöcke unter deine Füße.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (client.screen != null) {
			return;
		}
		BlockPos below = BlockPos.containing(client.player.getX(), client.player.getY() - 0.5, client.player.getZ());
		if (!client.level.getBlockState(below).canBeReplaced()) {
			return;
		}
		// Only full blocks that do not fall down.
		int slot = Items.bestHotbarSlot(client, stack -> stack.getItem() instanceof BlockItem item
				&& !(item.getBlock() instanceof FallingBlock)
				&& item.getBlock().defaultBlockState().isCollisionShapeFullBlock(client.level, below)
				? stack.getCount()
				: 0);
		if (slot < 0) {
			return;
		}
		for (Direction direction : Direction.values()) {
			BlockPos neighbour = below.relative(direction);
			if (direction == Direction.UP || client.level.getBlockState(neighbour).canBeReplaced()) {
				continue;
			}
			Direction face = direction.getOpposite();
			Vec3 point = Vec3.atCenterOf(neighbour).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
			int previous = client.player.getInventory().getSelectedSlot();
			client.player.getInventory().setSelectedSlot(slot);
			client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, new BlockHitResult(point, face, neighbour, false));
			client.player.swing(InteractionHand.MAIN_HAND);
			client.player.getInventory().setSelectedSlot(previous);
			return;
		}
	}
}
