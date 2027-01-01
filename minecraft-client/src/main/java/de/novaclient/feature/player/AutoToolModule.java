package de.novaclient.feature.player;

import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.util.Items;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class AutoToolModule extends Module {
	private final BoolSetting switchBack = bool("switch_back", "Danach zurück", true);
	private final BoolSetting spare = bool("spare", "Fast kaputtes Werkzeug schonen", true);
	private final ModeSetting prefer = mode("prefer", "Bei Erzen bevorzugen", "Schnellstes", "Glück", "Behutsamkeit");
	private final BoolSetting sneaking = bool("sneaking", "Nicht beim Schleichen", false);
	private int previousSlot = -1;

	public AutoToolModule() {
		super("auto_tool", "AutoTool", Category.PLAYER, "Nimmt beim Abbauen das beste Werkzeug.");
	}

	private double speed(ItemStack stack, BlockState state) {
		if (spare.on() && stack.isDamageableItem() && stack.getMaxDamage() - stack.getDamageValue() < 6) {
			return 1;
		}
		double speed = stack.getDestroySpeed(state);
		boolean ore = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().endsWith("_ore");
		if (speed > 1 && ore && prefer.index() > 0) {
			for (var entry : stack.getEnchantments().entrySet()) {
				if (entry.getKey().is(prefer.index() == 1 ? Enchantments.FORTUNE : Enchantments.SILK_TOUCH)) {
					speed += 100 * entry.getIntValue();
				}
			}
		}
		return speed;
	}

	@Override
	public void onTick(Minecraft client) {
		boolean mining = client.screen == null && !(sneaking.on() && client.player.isShiftKeyDown()) && client.options.keyAttack.isDown() && !client.player.isCreative()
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
		int slot = Items.bestHotbarSlot(client, stack -> speed(stack, state) - 1);
		int selected = client.player.getInventory().getSelectedSlot();
		if (slot >= 0 && slot != selected
				&& speed(client.player.getInventory().getItem(slot), state) > speed(client.player.getMainHandItem(), state)) {
			if (previousSlot < 0) {
				previousSlot = selected;
			}
			client.player.getInventory().setSelectedSlot(slot);
		}
	}
}
