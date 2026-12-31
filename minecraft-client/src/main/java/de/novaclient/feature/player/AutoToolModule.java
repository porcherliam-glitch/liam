package de.novaclient.feature.player;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.util.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class AutoToolModule extends Module {
	private final BoolSetting switchBack = bool("switch_back", "Danach zurück", true);
	private int previousSlot = -1;

	public AutoToolModule() {
		super("auto_tool", "AutoTool", Category.PLAYER, "Nimmt beim Abbauen das beste Werkzeug.");
	}

	@Override
	public void onTick(Minecraft client) {
		boolean mining = client.screen == null && client.options.keyAttack.isDown() && !client.player.isCreative()
				&& client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK;
		if (!mining) {
			if (previousSlot >= 0 && switchBack.on()) {
				client.player.getInventory().setSelectedSlot(previousSlot);
			}
			previousSlot = -1;
			return;
		}
		BlockState state = client.level.getBlockState(((BlockHitResult) client.hitResult).getBlockPos());
		// Speed 1 is what the bare hand does, so only faster items count.
		int slot = Items.bestHotbarSlot(client, stack -> stack.getDestroySpeed(state) - 1);
		int selected = client.player.getInventory().getSelectedSlot();
		if (slot >= 0 && slot != selected
				&& client.player.getInventory().getItem(slot).getDestroySpeed(state) > client.player.getMainHandItem().getDestroySpeed(state)) {
			if (previousSlot < 0) {
				previousSlot = selected;
			}
			client.player.getInventory().setSelectedSlot(slot);
		}
	}
}
