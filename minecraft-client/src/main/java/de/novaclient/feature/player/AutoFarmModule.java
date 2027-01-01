package de.novaclient.feature.player;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.util.Hotbar;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Harvests ripe crops and plants them again. */
public final class AutoFarmModule extends Module {
	private final NumberSetting range = number("range", "Umkreis", 4, 2, 5, 0.5);
	private final BoolSetting replant = bool("replant", "Neu anpflanzen", true);
	private final NumberSetting delay = number("delay", "Pause (Ticks)", 1, 0, 10, 1);
	private int wait;

	public AutoFarmModule() {
		super("auto_farm", "Auto Farm", Category.PLAYER, "Erntet reife Felder um dich und pflanzt sie neu an.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (--wait > 0 || client.screen != null) {
			return;
		}
		BlockPos center = client.player.blockPosition();
		int radius = (int) Math.ceil(range.get());
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -2, -radius), center.offset(radius, 2, radius))) {
			if (client.player.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) > range.get()) {
				continue;
			}
			BlockState state = client.level.getBlockState(pos);
			if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
				client.gameMode.startDestroyBlock(pos.immutable(), Direction.UP);
				client.player.swing(InteractionHand.MAIN_HAND);
				wait = delay.asInt() + 1;
				return;
			}
			if (replant.on() && state.is(Blocks.FARMLAND) && client.level.isEmptyBlock(pos.above())) {
				int slot = Hotbar.find(client, stack -> stack.getItem() instanceof BlockItem item && item.getBlock() instanceof CropBlock);
				if (slot >= 0) {
					Hotbar.useOn(client, pos.immutable(), Direction.UP, slot);
					wait = delay.asInt() + 1;
					return;
				}
			}
		}
	}
}
